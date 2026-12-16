#!/usr/bin/env python3
"""Exercise the real isolated RuoYi authentication and weighing HTTP contracts."""
import argparse
import base64
import hashlib
import json
import time
import urllib.error
import urllib.parse
import urllib.request
from decimal import Decimal
from pathlib import Path

AUTH = "/admin-api/system/auth"
WEIGHING = "/admin-api/sanitation/weighing"
QUERY = "sanitation:weighing:query"
ORIGINAL = "sanitation:weighing:original"
EXPECTED = {
    13401: (1301, True, True, 2, "60"),
    13402: (1301, True, True, 1, "60"),
    13403: (1301, True, True, 1, "0"),
    13404: (1301, True, False, 2, "60"),
    13405: (1301, False, False, 0, "0"),
    13406: (1302, True, True, 0, "0"),
    13407: (1301, True, True, 0, "0"),
}


def require(condition, description):
    if not condition:
        raise RuntimeError(description)


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, newurl):
        return None


class Web:
    def __init__(self, work):
        info = json.loads((work / "identity.json").read_text())
        port = info["server_port"]
        require(1024 < port < 65536, "Unsafe server port")
        self.base = f"http://127.0.0.1:{port}"
        self.opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect())
        self.secrets = json.loads((work / "web-secrets.json").read_text())["users"]
        self.tokens = json.loads((work / "secrets.json").read_text())
        self.steps = []

    def request(self, name, tenant=None, token=None, params=None, body=None, method="GET"):
        url = self.base + name
        if params is not None:
            url += "?" + urllib.parse.urlencode(params)
        headers = {"Accept": "application/json"}
        if tenant is not None:
            headers["tenant-id"] = str(tenant)
        if token:
            headers["Authorization"] = "Bearer " + token
        if body is not None:
            if isinstance(body, bytes):
                headers["Content-Type"] = "application/octet-stream"
            else:
                headers["Content-Type"] = "application/json"
                body = json.dumps(body).encode()
        request = urllib.request.Request(url, headers=headers, data=body, method=method)
        try:
            response = self.opener.open(request, timeout=10)
        except urllib.error.HTTPError as error:
            response = error
        with response:
            data = json.loads(response.read())
        code = data.get("code")
        self.steps.append({"method": method, "path": name, "tenant": tenant, "http": response.code, "code": code})
        return code, data.get("data")

    def login(self, user, tenant):
        code, data = self.request(AUTH + "/login", tenant, body={
            "username": f"eng13lab{user}", "password": self.secrets[str(user)],
        }, method="POST")
        require(code == 0 and data and int(data["userId"]) == user,
                f"Real RuoYi login failed for approved user ID {user}, code={code}")
        return data


def authenticate(web, do_logout):
    users = {}
    for user, (tenant, query, original, _, _) in EXPECTED.items():
        data = web.login(user, tenant)
        access_token = data["accessToken"]
        code, perms = web.request(AUTH + "/get-permission-info", tenant, access_token)
        require(code == 0 and int(perms["user"]["id"]) == user, "Authenticated user ID mismatch")
        require((QUERY in perms["permissions"]) == query, "Query permission mapping mismatch")
        require((ORIGINAL in perms["permissions"]) == original, "Original permission mapping mismatch")
        require(perms["roles"] and "super_admin" not in perms["roles"], "Invalid test role")
        if do_logout:
            code, fresh = web.request(AUTH + "/refresh-token", tenant, params={
                "refreshToken": data["refreshToken"]}, method="POST")
            require(code == 0 and fresh["accessToken"] != access_token, "Real refresh failed")
            access_token = fresh["accessToken"]
            code, _ = web.request(AUTH + "/get-permission-info", tenant, access_token)
            require(code == 0, "Refreshed token not accepted")
            code, _ = web.request(AUTH + "/logout", tenant, access_token, method="POST")
            require(code == 0, "Logout failed")
            code, _ = web.request(AUTH + "/get-permission-info", tenant, access_token)
            require(code != 0, "Revoked token still accepted")
        users[user] = access_token
    return users


def verify_weighing(web, users, original_paths):
    originals = [path.read_bytes() for path in original_paths]
    require([hashlib.sha256(raw).hexdigest() for raw in originals] == [
        "cc195cd9753b944bfe3e3d2350eba8dc60904e5a68a29241c5fbc8fbdeb7b5d7",
        "4cba112440095068ee182c970213f7f7fb6b7aad8c617a1c85013faacb05a725",
    ], "MOBA originals do not match the approved Git blobs")
    for token_key, raw in zip(("token_a", "token_b"), originals):
        code, data = web.request("/sanitation/test/ingress/moba", token=web.tokens[token_key], body=raw, method="POST")
        require(code == 0 and data in ("COMMITTED", "DUPLICATE_COMMITTED"), "Actual MOBA ingress did not commit")
    for _ in range(25):
        code, data = web.request(WEIGHING + "/summary", 1301, users[13401])
        if code == 0 and data and int(data["recordCount"]) == 2:
            break
        time.sleep(2)
    for user, (tenant, query, original, count, net) in EXPECTED.items():
        code, result = web.request(WEIGHING + "/page", tenant, users[user], dict(pageNo=1, pageSize=1))
        if not query:
            require(code != 0, "Query-denied account accessed weighing page")
            continue
        require(code == 0 and int(result["total"]) == count, f"Page scope mismatch for {user}")
        code, summary = web.request(WEIGHING + "/summary", tenant, users[user], dict(pageNo=1, pageSize=1))
        require(code == 0 and int(summary["recordCount"]) == count and
                Decimal(str(summary["reportedNetWeight"])) == Decimal(net) and int(summary["confirmedCount"]) == 0,
                f"Summary scope or amount mismatch for {user}")
    paged_ids = []
    for number in (1, 2):
        code, page = web.request(WEIGHING + "/page", 1301, users[13401],
                                 dict(pageNo=number, pageSize=1))
        require(code == 0 and page["total"] == 2 and len(page["list"]) == 1,
                "Real pagination did not return one row")
        paged_ids.append(page["list"][0]["id"])
    require(paged_ids[0] != paged_ids[1], "Adjacent pages returned the same weighing record")
    ids = []
    for project, raw in zip((13201, 13202), originals):
        code, result = web.request(WEIGHING + "/page", 1301, users[13401],
                                   dict(pageNo=1, pageSize=10, projectId=project))
        require(code == 0 and int(result["total"]) == 1, "Project filter mismatch")
        record = result["list"][0]
        ids.append(record["id"])
        vehicle = 13301 if project == 13201 else 13302
        code, vehicle_page = web.request(WEIGHING + "/page", 1301, users[13401],
                                        dict(pageNo=1, pageSize=10, vehicleId=vehicle))
        require(code == 0 and vehicle_page["total"] == 1 and
                vehicle_page["list"][0]["id"] == record["id"], "Vehicle filter mismatch")
        code, detail = web.request(WEIGHING + "/get", 1301, users[13401], dict(id=record["id"]))
        require(code == 0 and int(detail["record"]["projectId"]) == project, "Detail mismatch")
        require(len(detail["bins"]) == (1 if project == 13201 else 0), "Bin-detail count mismatch")
        code, original = web.request(WEIGHING + "/original", 1301, users[13401], dict(id=record["id"]))
        require(code == 0 and base64.b64decode(original["originalBase64"], validate=True) == raw
                and original["sha256"] == hashlib.sha256(raw).hexdigest(), "Original bytes or SHA-256 mismatch")
    require(set(paged_ids) == set(ids), "Paginated records did not cover both approved projects")
    for user, tenant, endpoint, item_id in [
        (13402, 1301, "/get", ids[1]), (13402, 1301, "/original", ids[1]),
        (13403, 1301, "/get", ids[0]), (13404, 1301, "/original", ids[0]),
        (13405, 1301, "/original", ids[0]), (13406, 1302, "/get", ids[0]),
        (13406, 1301, "/get", ids[0]), (13407, 1301, "/get", ids[0]),
    ]:
        code, _ = web.request(WEIGHING + endpoint, tenant, users[user], dict(id=item_id))
        require(code != 0, f"Unauthorized record was returned to {user}")
    code, _ = web.request(WEIGHING + "/page", 1301, params=dict(pageNo=1, pageSize=1))
    require(code != 0, "Anonymous query was accepted")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--work", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--originals", nargs=2, type=Path)
    args = parser.parse_args()
    web = Web(args.work)
    try:
        users = authenticate(web, do_logout=not args.originals)
        if args.originals:
            verify_weighing(web, users, args.originals)
    finally:
        args.output.write_text(json.dumps(web.steps, indent=2))


if __name__ == "__main__":
    main()
