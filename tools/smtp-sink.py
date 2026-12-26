#!/usr/bin/env python3
import socket
import threading
from pathlib import Path

HOST = "127.0.0.1"
PORT = 2525
LOG = Path("/tmp/engage-smtp-sink.log")


def handle(conn: socket.socket) -> None:
    reader = conn.makefile("rb")
    writer = conn.makefile("wb")

    def send(line: str) -> None:
        writer.write((line + "\r\n").encode("utf-8"))
        writer.flush()

    send("220 engage-sink")
    data_mode = False
    chunks: list[str] = []
    while True:
        raw = reader.readline()
        if not raw:
            break
        line = raw.decode("utf-8", "replace").rstrip("\r\n")
        upper = line.upper()
        if data_mode:
            if line == ".":
                with LOG.open("a", encoding="utf-8") as handle:
                    handle.write("\n---\n" + "\n".join(chunks) + "\n")
                send("250 stored")
                data_mode = False
                chunks = []
            else:
                chunks.append(line)
            continue
        if upper.startswith("EHLO") or upper.startswith("HELO"):
            send("250-engage-sink")
            send("250 AUTH PLAIN LOGIN")
        elif upper.startswith("AUTH LOGIN"):
            send("334 VXNlcm5hbWU6")
            reader.readline()
            send("334 UGFzc3dvcmQ6")
            reader.readline()
            send("235 authenticated")
        elif upper.startswith("AUTH PLAIN"):
            if line.strip().upper() == "AUTH PLAIN":
                send("334")
                reader.readline()
            send("235 authenticated")
        elif upper.startswith("DATA"):
            send("354 end with .")
            data_mode = True
        elif upper.startswith("QUIT"):
            send("221 bye")
            break
        else:
            send("250 ok")
    conn.close()


def main() -> None:
    LOG.write_text("")
    server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    server.bind((HOST, PORT))
    server.listen(20)
    print(f"SMTP sink listening on {HOST}:{PORT}", flush=True)
    while True:
        conn, _ = server.accept()
        threading.Thread(target=handle, args=(conn,), daemon=True).start()


if __name__ == "__main__":
    main()
