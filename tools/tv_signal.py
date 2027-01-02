"""A loopback-only 720p60 HLS source for repeatable Android TV playback tests."""
import argparse
import json
import re
import subprocess
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlsplit


ROOT = Path(__file__).resolve().parents[1]
MEDIA = ROOT / "build" / "tv-signal"
PORT = 18765
LENGTH = 1800


def encode(ffmpeg):
    MEDIA.mkdir(parents=True, exist_ok=True)
    source = (
        "smptebars=size=1280x720:rate=60,"
        "drawtext=fontfile=app/src/main/res/font/jetbrains_mono.ttf:"
        "text='VORTIX    720p60    %{n}':fontsize=48:fontcolor=white:"
        "box=1:boxcolor=black:boxborderw=20:x=320+230*sin(2*t):y=300"
    )
    subprocess.run([
        str(Path(ffmpeg).resolve()), "-hide_banner", "-loglevel", "error", "-y",
        "-f", "lavfi", "-i", source, "-t", str(LENGTH), "-an", "-c:v", "libx264",
        "-threads", "2", "-preset", "ultrafast", "-tune", "zerolatency", "-crf", "22",
        "-pix_fmt", "yuv420p", "-g", "60", "-sc_threshold", "0", "-f", "hls",
        "-hls_time", "1", "-hls_list_size", "0", "-hls_segment_filename",
        str(MEDIA / "%05d.ts"), str(MEDIA / "index.m3u8")
    ], cwd=ROOT, check=True)


class Signal(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *args):
        pass

    def do_GET(self):
        # Synthetic Xtream catalog for error recovery. No request logging,
        # account store, provider connections or real credentials are needed.
        request = urlsplit(self.path)
        if request.path == "/player_api.php":
            action = parse_qs(request.query).get("action", [""])[0]
            catalog = {
                "": {"user_info": {"auth": 1, "status": "Active"}},
                "get_live_categories": [{"category_id": "7", "category_name": "TV Lab"}],
                "get_live_streams": [
                    {"stream_id": 1, "category_id": "7", "name": "Malformed HLS", "num": 1},
                    {"stream_id": 2, "category_id": "7", "name": "Rejected request", "num": 2},
                ],
            }
            return self.send_data(json.dumps(catalog.get(action, [])).encode(), "application/json")
        if request.path == "/xmltv.php":
            return self.send_data(b"<tv/>", "application/xml")
        if request.path == "/live/lab/lab/1.m3u8":
            return self.send_data(b"invalid playlist\n", "application/vnd.apple.mpegurl")
        if request.path == "/live/lab/lab/1.ts":
            data = b"".join((MEDIA / f"{i:05d}.ts").read_bytes() for i in range(30))
            return self.send_data(data, "video/mp2t")
        if request.path == "/live/lab/lab/2.m3u8":
            return self.send_error(403, "Synthetic failure")
        if self.path == "/lab.m3u":
            content = "#EXTM3U\n" + "".join(
                f'#EXTINF:-1 tvg-chno="{n}" group-title="TV Lab",Signal {n}\n'
                f'http://127.0.0.1:{PORT}/{n}.m3u8\n' for n in range(901, 906)
            )
            return self.send_data(content.encode(), "audio/x-mpegurl")
        match = re.fullmatch(r"/(90[1-5])\.m3u8", self.path)
        if match:
            # Offset each channel's moving counter so a switch is visible on screen.
            channel = int(match[1])
            first = int(time.monotonic() - self.server.started) + (channel - 901) * 12
            if first + 8 > LENGTH:
                return self.send_error(410, "Restart the test source for another run")
            content = (
                "#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-TARGETDURATION:1\n"
                f"#EXT-X-MEDIA-SEQUENCE:{first}\n#EXT-X-INDEPENDENT-SEGMENTS\n"
            )
            for segment in range(first, first + 8):
                content += f"#EXTINF:1.000,\n/{channel}/{segment:05d}.ts\n"
            return self.send_data(content.encode(), "application/vnd.apple.mpegurl")
        match = re.fullmatch(r"/90[1-5]/([0-9]{5}\.ts)", self.path)
        if match:
            path = MEDIA / match[1]
            if path.is_file():
                return self.send_data(path.read_bytes(), "video/mp2t")
        self.send_error(404)

    def send_data(self, data, mime):
        self.send_response(200)
        self.send_header("Content-Type", mime)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        try:
            self.wfile.write(data)
        except (ConnectionResetError, BrokenPipeError):
            pass


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--encode", metavar="FFMPEG", help="generate the silent signal and exit")
    options = parser.parse_args()
    if options.encode:
        encode(options.encode)
    else:
        if not (MEDIA / f"{LENGTH-1:05d}.ts").is_file():
            parser.error("Generate segments with --encode first")
        with ThreadingHTTPServer(("127.0.0.1", PORT), Signal) as server:
            server.started = time.monotonic()
            print(f"http://127.0.0.1:{PORT}/lab.m3u", flush=True)
            try:
                server.serve_forever()
            except KeyboardInterrupt:
                pass
