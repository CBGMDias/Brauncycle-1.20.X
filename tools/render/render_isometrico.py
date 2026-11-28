"""Renderiza modelos de bloco do Blockbench em vista isometrica para a pagina e o README.

Uso: python tools/render/render_isometrico.py

Le os modelos JSON e as texturas do proprio mod e gera PNGs com fundo transparente em docs/img/.
Suporta apenas elementos sem rotacao (como os modelos atuais), com z-buffer e superamostragem 2x.
Sem dependencias externas: decodifica e codifica PNG com zlib e struct.
"""
import json
import math
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/brauncycle"
OUT = ROOT / "docs/img"

# Iluminacao fixa por face, como no inventario do Minecraft.
SHADE = {"up": 1.0, "north": 0.86, "south": 0.86, "east": 0.68, "west": 0.68, "down": 0.5}


def read_png(path_or_bytes):
    data = path_or_bytes if isinstance(path_or_bytes, bytes) else Path(path_or_bytes).read_bytes()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", "arquivo nao e PNG"
    pos, idat, palette, trns = 8, b"", None, None
    while pos < len(data):
        length, tag = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert depth == 8 and interlace == 0, "PNG nao suportado"
        elif tag == b"PLTE":
            palette = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif tag == b"tRNS":
            trns = body
        elif tag == b"IDAT":
            idat += body
        pos += 12 + length
    channels = {6: 4, 2: 3, 3: 1, 4: 2, 0: 1}[ctype]
    raw = zlib.decompress(idat)
    stride = width * channels
    rows, prev, i = [], bytearray(stride), 0
    for _ in range(height):
        kind = raw[i]
        line = bytearray(raw[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - channels] if x >= channels else 0
            b = prev[x]
            c = prev[x - channels] if x >= channels else 0
            if kind == 1:
                line[x] = (line[x] + a) & 255
            elif kind == 2:
                line[x] = (line[x] + b) & 255
            elif kind == 3:
                line[x] = (line[x] + (a + b) // 2) & 255
            elif kind == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        rows.append(line)
        prev = line
    pixels = []
    for line in rows:
        row = []
        for x in range(width):
            px = line[x * channels:(x + 1) * channels]
            if ctype == 6:
                row.append(tuple(px))
            elif ctype == 2:
                row.append((*px, 255))
            elif ctype == 3:
                idx = px[0]
                alpha = trns[idx] if trns and idx < len(trns) else 255
                row.append((*palette[idx], alpha))
            elif ctype == 4:
                row.append((px[0], px[0], px[0], px[1]))
            else:
                row.append((px[0], px[0], px[0], 255))
        pixels.append(row)
    return width, height, pixels


def write_png(path, width, height, pixels):
    raw = b"".join(b"\x00" + bytes(c for px in row for c in px) for row in pixels)

    def chunk(tag, body):
        return struct.pack(">I", len(body)) + tag + body + struct.pack(">I", zlib.crc32(tag + body) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    Path(path).write_bytes(png)


def sub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def norm(a):
    length = math.sqrt(dot(a, a))
    return (a[0] / length, a[1] / length, a[2] / length)


def face_geometry(face, f, t):
    """Canto de origem (u=0, v=0) e vetores das direcoes u e v de cada face, nas convencoes do Minecraft."""
    (x1, y1, z1), (x2, y2, z2) = f, t
    return {
        "north": ((x2, y2, z1), (x1 - x2, 0, 0), (0, y1 - y2, 0), (0, 0, -1)),
        "south": ((x1, y2, z2), (x2 - x1, 0, 0), (0, y1 - y2, 0), (0, 0, 1)),
        "east": ((x2, y2, z2), (0, 0, z1 - z2), (0, y1 - y2, 0), (1, 0, 0)),
        "west": ((x1, y2, z1), (0, 0, z2 - z1), (0, y1 - y2, 0), (-1, 0, 0)),
        "up": ((x1, y2, z1), (x2 - x1, 0, 0), (0, 0, z2 - z1), (0, 1, 0)),
        "down": ((x1, y1, z2), (x2 - x1, 0, 0), (0, 0, z1 - z2), (0, -1, 0)),
    }[face]


def cube_all_elements():
    """Elementos equivalentes ao modelo minecraft:block/cube_all (um cubo inteiro com a mesma textura)."""
    faces = {f: {"uv": [0, 0, 16, 16], "texture": "#all"} for f in ("north", "south", "east", "west", "up", "down")}
    return [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]


def render(model_name, out_name, camera=(0.75, 0.82, -1.0), size=320, supersample=2):
    model = json.loads((ASSETS / f"models/block/{model_name}.json").read_text(encoding="utf-8"))
    if model.get("parent") == "minecraft:block/cube_all":
        model["elements"] = cube_all_elements()
    textures = {}
    for key, ref in model["textures"].items():
        if key != "particle":
            textures[key] = read_png(ASSETS / f"textures/{ref.split(':')[1]}.png")
    render_model(model, textures, OUT / out_name, camera, size, supersample)


def render_model(model, textures, out_path, camera=(0.75, 0.82, -1.0), size=320, supersample=2):
    """textures: chave da textura no modelo (sem #) -> (largura, altura, pixels)."""

    to_camera = norm(camera)
    forward = (-to_camera[0], -to_camera[1], -to_camera[2])
    right = norm(cross(forward, (0, 1, 0)))
    up = cross(right, forward)

    # Enquadra o modelo pelos cantos de todos os elementos.
    corners = []
    for e in model["elements"]:
        for x in (e["from"][0], e["to"][0]):
            for y in (e["from"][1], e["to"][1]):
                for z in (e["from"][2], e["to"][2]):
                    corners.append((dot((x, y, z), right), -dot((x, y, z), up)))
    min_x = min(c[0] for c in corners)
    max_x = max(c[0] for c in corners)
    min_y = min(c[1] for c in corners)
    max_y = max(c[1] for c in corners)
    n = size * supersample
    margin = 0.06 * n
    scale = (n - 2 * margin) / max(max_x - min_x, max_y - min_y)
    off_x = (n - (max_x - min_x) * scale) / 2 - min_x * scale
    off_y = (n - (max_y - min_y) * scale) / 2 - min_y * scale

    def project(p):
        return dot(p, right) * scale + off_x, -dot(p, up) * scale + off_y

    color = [[(0, 0, 0, 0)] * n for _ in range(n)]
    depth = [[math.inf] * n for _ in range(n)]

    for element in model["elements"]:
        rot = element.get("rotation")
        assert not rot or rot.get("angle", 0) == 0, "elementos rotacionados nao sao suportados"
        for face, info in element["faces"].items():
            origin, du, dv, normal = face_geometry(face, element["from"], element["to"])
            if dot(normal, to_camera) <= 0:
                continue
            u1, v1, u2, v2 = info["uv"]
            tw, th, tex = textures[info.get("texture", "#0").lstrip("#")]
            # No Minecraft a UV vai sempre de 0 a 16, qualquer que seja o tamanho da textura.
            su, sv = tw / 16, th / 16
            o = project(origin)
            a = project((origin[0] + du[0], origin[1] + du[1], origin[2] + du[2]))
            b = project((origin[0] + dv[0], origin[1] + dv[1], origin[2] + dv[2]))
            ax, ay = a[0] - o[0], a[1] - o[1]
            bx, by = b[0] - o[0], b[1] - o[1]
            det = ax * by - ay * bx
            if abs(det) < 1e-9:
                continue
            xs = [o[0], a[0], b[0], a[0] + bx]
            ys = [o[1], a[1], b[1], a[1] + by]
            shade = SHADE[face]
            for py in range(max(0, int(min(ys))), min(n, int(max(ys)) + 2)):
                for px in range(max(0, int(min(xs))), min(n, int(max(xs)) + 2)):
                    rx, ry = px + 0.5 - o[0], py + 0.5 - o[1]
                    s = (rx * by - ry * bx) / det
                    t = (ax * ry - ay * rx) / det
                    if not (0 <= s <= 1 and 0 <= t <= 1):
                        continue
                    world = (origin[0] + s * du[0] + t * dv[0],
                             origin[1] + s * du[1] + t * dv[1],
                             origin[2] + s * du[2] + t * dv[2])
                    d = dot(world, forward)
                    if d >= depth[py][px]:
                        continue
                    tu = min(tw - 1, max(0, int((u1 + s * (u2 - u1)) * su - (1e-6 if u2 < u1 else 0))))
                    tv = min(th - 1, max(0, int((v1 + t * (v2 - v1)) * sv - (1e-6 if v2 < v1 else 0))))
                    r, g, bb, alpha = tex[tv][tu]
                    if alpha < 16:
                        continue
                    depth[py][px] = d
                    color[py][px] = (round(r * shade), round(g * shade), round(bb * shade), 255)

    # Reduz a superamostragem com media de cor ponderada pelo alfa.
    out = []
    for y in range(size):
        row = []
        for x in range(size):
            acc = [0, 0, 0, 0]
            for yy in range(supersample):
                for xx in range(supersample):
                    r, g, b, a = color[y * supersample + yy][x * supersample + xx]
                    acc[0] += r * a
                    acc[1] += g * a
                    acc[2] += b * a
                    acc[3] += a
            if acc[3] == 0:
                row.append((0, 0, 0, 0))
            else:
                row.append((acc[0] // acc[3], acc[1] // acc[3], acc[2] // acc[3], acc[3] // supersample ** 2))
        out.append(row)
    Path(out_path).parent.mkdir(parents=True, exist_ok=True)
    write_png(out_path, size, size, out)
    print("gerado", out_path)


if __name__ == "__main__":
    render("recycle_station", "estacao_iso.png")
    render("trash_pile", "pilha_iso.png", size=200)
