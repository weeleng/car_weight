/* PC reference codec. It shares no generated layout or CRC code with Java. */
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <time.h>
#include <openssl/crypto.h>
#include <openssl/evp.h>
#include <openssl/hmac.h>

enum { MIN = 106, MAX = 4096 };

static uint16_t read16(const unsigned char *p) {
    return (uint16_t)(p[0] + 256u * p[1]);
}

static void put16(unsigned char *p, unsigned value) {
    p[0] = value & 255u;
    p[1] = (value >> 8) & 255u;
}

static int all_zero(const unsigned char *p, size_t n) {
    unsigned result = 0;
    while (n--) result |= *p++;
    return !result;
}

/* Four bits per iteration, using a polynomial-derived nibble lookup. */
static uint16_t modbus(const unsigned char *p, size_t n) {
    static const uint16_t table[] = {
        0x0000, 0xcc01, 0xd801, 0x1400, 0xf001, 0x3c00, 0x2800, 0xe401,
        0xa001, 0x6c00, 0x7800, 0xb401, 0x5000, 0x9c01, 0x8801, 0x4400
    };
    uint16_t crc = 0xffff;
    while (n--) {
        crc ^= *p++;
        crc = (crc >> 4) ^ table[crc & 15];
        crc = (crc >> 4) ^ table[crc & 15];
    }
    return crc;
}

static int authenticate(const unsigned char *p, size_t end, const unsigned char *key,
                        int direction, unsigned char *result) {
    static const unsigned char domain[] = "VWCP-FRAME-V1";
    unsigned char signed_bytes[MAX + sizeof domain];
    unsigned size;
    memcpy(signed_bytes, domain, sizeof domain - 1);
    signed_bytes[sizeof domain - 1] = direction;
    memcpy(signed_bytes + sizeof domain, p, end);
    return HMAC(EVP_sha256(), key, 32, signed_bytes, end + sizeof domain, result, &size)
        != NULL && size == 32;
}

static int verify(const unsigned char *p, size_t length, const unsigned char *key, int dir) {
    static const unsigned char types[] = {1,2,3,4,5,6,7,16,17,18,19,32,33,48,49,50,63,64,65};
    static const unsigned char highest[] = {255,255,255,255,255,255,255,255};
    static const unsigned char nonce[16] = {2};
    if (length < MIN || length > MAX || p[0] != 0xaa || p[1] != 0x55
            || read16(p + 6) != length || read16(p + 52) != length - MIN)
        return 0;
    size_t end = length - 34;
    if (modbus(p, end) != read16(p + end) || p[2] != 1 || p[3] != 0
            || memchr(types, p[4], sizeof types) == NULL || (p[5] & 252) != 0
            || all_zero(p + 8, 4) || ((p[51] & 128) && memcmp(p + 44, highest, 8))
            || (p[4] == 1 && length != 110))
        return 0;
    if (p[4] == 17 || p[4] == 18 || p[4] == 33 || p[4] == 49 || p[4] == 50) {
        if (all_zero(p + 12, 16) || all_zero(p + 28, 8) || all_zero(p + 36, 8)
                || memcmp(p + 36, highest, 8) == 0)
            return 0;
    }
    unsigned version = read16(p + 54);
    if (version == 0)
        return p[4] <= 3 && all_zero(p + 28, 16) && all_zero(p + 56, 16)
            && all_zero(p + end + 2, 32);
    unsigned char tag[32];
    return key != NULL && version == 7 && !all_zero(p + 12, 16) && !memcmp(p + 56, nonce, sizeof nonce)
        && authenticate(p, end + 2, key, dir, tag) && CRYPTO_memcmp(tag, p + end + 2, 32) == 0;
}

static int encode(unsigned char *p, size_t size, const unsigned char *key, int direction) {
    if (size < 72 || size > MAX - 34) return 0;
    put16(p + 6, size + 34);
    put16(p + 52, size - 72);
    put16(p + size, modbus(p, size));
    memset(p + size + 2, 0, 32);
    return !key || authenticate(p, size + 2, key, direction, p + size + 2);
}

static int bench(unsigned char *p, size_t size, const unsigned char *key, int direction) {
    if (!encode(p, size, key, direction) || !verify(p, size + 34, key, direction)) return 1;
    for (int round = 0; round < 4; ++round) {
        const int runs = 10000;
        clock_t start = clock();
        for (int i = 0; i < runs; ++i) {
            if (!encode(p, size, key, direction)) return 2;
        }
        clock_t encoded = clock();
        for (int i = 0; i < runs; ++i) {
            if (!verify(p, size + 34, key, direction)) return 2;
        }
        clock_t decoded = clock();
        if (round)
            printf("c.authframe.%zu encodeUs=%.3f decodeUs=%.3f\n", size + 34,
                   (double)(encoded - start) * 1e6 / (CLOCKS_PER_SEC * (double)runs),
                   (double)(decoded - encoded) * 1e6 / (CLOCKS_PER_SEC * (double)runs));
    }
    return 0;
}

/* Private synthetic key is passed via stdin with the source bytes, never on argv. */
int main(int argc, char **argv) {
    unsigned char bytes[MAX + 1], key[32];
    if (argc != 3 || (strcmp(argv[2], "1") && strcmp(argv[2], "2"))) return 2;
    int dir = argv[2][0] - '0';
    int keyed = getchar();
    if (keyed != 0 && keyed != 1) return 2;
    if (keyed && fread(key, 1, sizeof key, stdin) != sizeof key) return 2;
    size_t size = fread(bytes, 1, sizeof bytes, stdin);
    if (ferror(stdin)) return 2;
    if (!strcmp(argv[1], "bench")) return bench(bytes, size, keyed ? key : NULL, dir);
    if (!strcmp(argv[1], "encode")) {
        /* Input is an independently assembled 72-byte header and payload. */
        if (!encode(bytes, size, keyed ? key : NULL, dir)) return 1;
        size += 34;
    } else if (strcmp(argv[1], "decode")) return 2;
    if (!verify(bytes, size, keyed ? key : NULL, dir)) return 1;
    if (strcmp(argv[1], "encode") == 0) return fwrite(bytes, 1, size, stdout) != size ? 2 : 0;
    /* Return decoded fields independently of host endianness. */
    printf("%u %u %u %u %u ", bytes[2], bytes[3], bytes[4], bytes[5], read16(bytes + 6));
    for (int idx = 11; idx >= 8; --idx) printf("%02x", bytes[idx]);
    putchar(' ');
    for (int idx = 12; idx < 28; ++idx) printf("%02x", bytes[idx]);
    for (int field = 28; field <= 44; field += 8) {
        putchar(' ');
        for (int idx = field + 7; idx >= field; --idx) printf("%02x", bytes[idx]);
    }
    printf(" %u %u %04x\n", read16(bytes + 52), read16(bytes + 54), read16(bytes + size - 34));
    return 0;
}
