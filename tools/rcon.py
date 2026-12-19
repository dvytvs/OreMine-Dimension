#!/usr/bin/env python3
"""Minimal Minecraft RCON client (no external dependencies)."""
import socket
import struct
import sys
import time


class Rcon:
    def __init__(self, host, port, password, timeout=10.0):
        self.sock = socket.create_connection((host, port), timeout=timeout)
        self.sock.settimeout(timeout)
        self.req_id = 0
        self._send(3, password)
        self._recv()

    def _send(self, ptype, payload):
        self.req_id += 1
        data = struct.pack("<ii", self.req_id, ptype) + payload.encode("utf-8") + b"\x00\x00"
        self.sock.sendall(struct.pack("<i", len(data)) + data)
        return self.req_id

    def _recv(self):
        raw_len = self._read(4)
        length = struct.unpack("<i", raw_len)[0]
        data = self._read(length)
        req_id, ptype = struct.unpack("<ii", data[:8])
        return req_id, ptype, data[8:-2].decode("utf-8", errors="replace")

    def _read(self, n):
        buf = b""
        while len(buf) < n:
            chunk = self.sock.recv(n - len(buf))
            if not chunk:
                raise ConnectionError("connection closed")
            buf += chunk
        return buf

    def command(self, cmd):
        self._send(2, cmd)
        _, _, body = self._recv()
        return body

    def close(self):
        self.sock.close()


def main():
    cmd = sys.argv[1] if len(sys.argv) > 1 else ""
    rcon = Rcon("127.0.0.1", 25575, "oremine")
    try:
        print(rcon.command(cmd))
    finally:
        rcon.close()


if __name__ == "__main__":
    main()
