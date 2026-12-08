from hashlib import sha256
from pathlib import Path
import subprocess
import time
from mysql_probe import db, write, query, authoritative

DOCKER = ['docker','--host=unix:///var/run/docker.sock']
NAME = 'eng002g05cp05-mysql-1'
with db() as uncommitted, uncommitted.cursor() as cur:
    cur.execute("INSERT INTO authority(issuer,device_uid,epoch,event_seq,tenant,project,auth_version,committed_at_utc) "
                "VALUES('LAB','DEV',0,999,'A','P',1,UTC_TIMESTAMP(3))")
    before=query('SELECT id,issuer,device_uid,epoch,event_seq,tenant,project,HEX(original.payload),HEX(digest),event_id '
                 'FROM authority JOIN original ON record_id=id JOIN outbox USING(record_id) ORDER BY id')
    mount=lambda: subprocess.check_output(DOCKER+['inspect','--format','{{range .Mounts}}{{.Name}} {{end}}',NAME],text=True).strip()
    volume=mount()
    subprocess.run(DOCKER+['kill','--signal','KILL',NAME],check=True)
    subprocess.run(DOCKER+['start',NAME],check=True)
    assert mount()==volume and 'eng002g05cp05_mysql_data' in volume
    for retry in range(30):
        try:
            after=query('SELECT id,issuer,device_uid,epoch,event_seq,tenant,project,HEX(original.payload),HEX(digest),event_id '
                        'FROM authority JOIN original ON record_id=id JOIN outbox USING(record_id) ORDER BY id')
            break
        except Exception as error:
            print('startup retry',retry,type(error).__name__,getattr(error,'args',(None,))[0],flush=True)
            time.sleep(1)
    else:
        raise RuntimeError('MySQL did not recover')
    assert before==after
    assert query('SELECT COUNT(*) FROM authority WHERE event_seq=999')==((0,),)
    assert all(sha256(bytes.fromhex(row[7])).hexdigest().upper()==row[8] for row in after)
    assert query('SELECT (SELECT COUNT(*) FROM authority),(SELECT COUNT(*) FROM original),(SELECT COUNT(*) FROM outbox)')==((len(after),)*3,)
    with db() as conn:
        assert write(conn,200)=='DUPLICATE_COMMITTED'
    print('same named volume',volume,'identity/original/outbox=',len(after),'uncommitted=0; full row comparison, digest and duplicate replay matched')
