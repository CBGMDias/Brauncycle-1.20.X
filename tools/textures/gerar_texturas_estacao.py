"""Gera as texturas da Estacao de Reciclagem (bloco 64x64 e interface 256x256).

Uso (a partir da raiz do repositorio):
    python tools/textures/gerar_texturas_estacao.py

Nao depende de bibliotecas externas. A textura do bloco segue o mapeamento UV do
modelo exportado pelo Blockbench (models/block/recycle_station.json), entao o
modelo nao precisa ser alterado. As versoes originais ficam em tools/textures/originais/.
"""
import json
import random
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/brauncycle"
MODEL = ASSETS / "models/block/recycle_station.json"
BLOCK_OUT = ASSETS / "textures/block/recycle_station.png"
GUI_OUT = ASSETS / "textures/gui/recycling_station_gui.png"


# ----------------------------------------------------------------------------- PNG

def write_png(path, width, height, pixels):
    raw = b"".join(b"\x00" + bytes(v for p in row for v in p) for row in pixels)

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    Path(path).write_bytes(b"\x89PNG\r\n\x1a\n"
                           + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
                           + chunk(b"IDAT", zlib.compress(raw, 9))
                           + chunk(b"IEND", b""))


def hex_color(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


class Canvas:
    def __init__(self, width, height):
        self.width, self.height = width, height
        self.px = [[(0, 0, 0, 0)] * width for _ in range(height)]

    def set(self, x, y, color):
        if 0 <= x < self.width and 0 <= y < self.height:
            self.px[y][x] = color

    def rect(self, x1, y1, x2, y2, color):
        """Preenche o retangulo [x1, x2) x [y1, y2)."""
        for y in range(y1, y2):
            for x in range(x1, x2):
                self.set(x, y, color)

    def save(self, path):
        write_png(path, self.width, self.height, self.px)


# ----------------------------------------------------------------------------- paleta

TRIM = [hex_color(c) for c in ("#1F5A2A", "#2A7234", "#3E9B4A", "#5EBD63", "#8AD98A")]
BODY = [hex_color(c) for c in ("#6F7B7F", "#A9B3B6", "#CFD6D8", "#E2E7E8", "#F4F6F6")]
STEEL = [hex_color(c) for c in ("#3B4247", "#5F686E", "#848D93", "#A9B2B7", "#C9D0D4")]
HOLE = [hex_color(c) for c in ("#15191B", "#1E2326", "#2B3134")]
# Cores da coleta seletiva (Resolucao CONAMA 275/2001): papel, plastico, metal e vidro.
BINS = [
    [hex_color(c) for c in ("#1E4E9A", "#2F6FD1", "#5B93E8")],
    [hex_color(c) for c in ("#9A2C24", "#D2463A", "#EE6E62")],
    [hex_color(c) for c in ("#A88514", "#E8C12F", "#F6DA6A")],
    [hex_color(c) for c in ("#1C7A33", "#2DB34A", "#6BD982")],
]

# Icone de ciclo (duas setas circulares), 8x8.
CYCLE_ICON = [
    "..####.#",
    ".##..###",
    "##...###",
    "#.......",
    ".......#",
    "###...##",
    "###..##.",
    "#.####..",
]

rng = random.Random(275)


def jitter(color, amount=5):
    """Pequena variacao de tom para a superficie nao parecer chapada."""
    d = rng.randint(-amount, amount)
    return tuple(max(0, min(255, c + d)) for c in color[:3]) + (color[3],)


# ----------------------------------------------------------------------------- bloco

def bevel(shades, w, h, lx, ly, noise=4):
    """Material generico com borda clara em cima/esquerda e escura embaixo/direita."""
    if w >= 3 and h >= 3:
        if lx == 0 or ly == 0:
            return shades[3]
        if lx == w - 1 or ly == h - 1:
            return shades[1]
    elif h >= 2 and ly == 0:
        return shades[3]
    return jitter(shades[2], noise)


def paint_front(lx, ly, w, h):
    # Linha 0: faixa verde. Linhas 1-8: painel claro com o icone. Linhas 9-11: cores da coleta.
    if ly == 0:
        return TRIM[3]
    if ly >= 9:
        bin_index = min(lx // 4, 3)
        if lx % 4 == 3:
            return BODY[0]
        return BINS[bin_index][{9: 2, 10: 1, 11: 0}[ly]]
    if lx == 0 or lx == w - 1:
        return BODY[1]
    icon_x = lx - 4
    if 0 <= icon_x < 8 and CYCLE_ICON[ly - 1][icon_x] == "#":
        return TRIM[1]
    if (lx, ly) in ((1, 1), (14, 1), (1, 8), (14, 8)):
        return BODY[0]
    return jitter(BODY[3] if ly == 1 else BODY[2], 3)


def paint_side(lx, ly, w, h):
    if ly == 0:
        return TRIM[3]
    if ly == h - 1:
        return TRIM[1]
    if lx == 0 or lx == w - 1:
        return BODY[1]
    # Grade de ventilacao no meio da lateral.
    if 4 <= lx <= w - 5 and 4 <= ly <= 7:
        return STEEL[1] if ly % 2 == 0 else BODY[1]
    if (lx, ly) in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
        return BODY[0]
    return jitter(BODY[3] if ly == 1 else BODY[2], 3)


def paint_back(lx, ly, w, h):
    color = paint_side(lx, ly, w, h)
    # Placa de identificacao verde na traseira.
    if 5 <= lx <= 10 and 2 <= ly <= 3:
        return TRIM[2] if ly == 2 else TRIM[1]
    return color


def paint_top(lx, ly, w, h):
    # lx = x do mundo, ly = z do mundo (z=0 e a frente). A frente fica sob o arco de entrada.
    if ly < 5 and 2 <= lx < 14:
        return HOLE[2] if ly == 0 else HOLE[1] if ly < 3 else HOLE[0]
    if lx == 0 or lx == w - 1 or ly == h - 1:
        return BODY[1]
    return jitter(BODY[2], 3)


def paint_bottom(lx, ly, w, h):
    return jitter(STEEL[1], 3)


def tray(lx, ly, w, h):
    # Bandejas traseiras: esteira de borracha com listras.
    return STEEL[0] if lx % 3 == 0 else STEEL[1]


def chute_top(lx, ly, w, h):
    # Topo do funil: grade de metal com frestas escuras.
    if lx == 0 or lx == w - 1 or ly == 0 or ly == h - 1:
        return STEEL[3]
    return HOLE[1] if lx % 2 == 1 else STEEL[2]


def element_painter(index, face):
    if index == 0:
        return {"north": paint_front, "south": paint_back, "east": paint_side, "west": paint_side,
                "up": paint_top, "down": paint_bottom}[face]
    if index in (1, 2):
        return tray if face == "up" else (lambda lx, ly, w, h: bevel(STEEL, w, h, lx, ly, 2))
    if index in (3, 4, 5, 6, 7):  # arco de entrada (pilares e travessa)
        return lambda lx, ly, w, h: bevel(TRIM, w, h, lx, ly, 3)
    if index == 9 and face == "up":
        return chute_top
    return lambda lx, ly, w, h: bevel(STEEL, w, h, lx, ly, 3)  # paredes do funil


def build_block_texture():
    model = json.loads(MODEL.read_text(encoding="utf-8"))
    scale = model.get("texture_size", [16, 16])[0] // 16
    canvas = Canvas(16 * scale, 16 * scale)

    for index, element in enumerate(model["elements"]):
        for face, data in element["faces"].items():
            u1, v1, u2, v2 = (round(c * scale) for c in data["uv"])
            x1, x2 = sorted((u1, u2))
            y1, y2 = sorted((v1, v2))
            w, h = x2 - x1, y2 - y1
            painter = element_painter(index, face)
            for py in range(h):
                for px in range(w):
                    # Converte para coordenadas da face como ela aparece no mundo (desfaz espelhamentos).
                    lx = w - 1 - px if u1 > u2 else px
                    ly = h - 1 - py if v1 > v2 else py
                    canvas.set(x1 + px, y1 + py, painter(lx, ly, w, h))
    canvas.save(BLOCK_OUT)


# ----------------------------------------------------------------------------- interface

GUI_BG = hex_color("#C6C6C6")
GUI_LIGHT = hex_color("#FFFFFF")
GUI_SHADOW = hex_color("#555555")
GUI_EDGE = hex_color("#000000")
SLOT_DARK = hex_color("#373737")
SLOT_FILL = hex_color("#8B8B8B")
GOLD = [hex_color(c) for c in ("#7A5A10", "#C9961F", "#F2CC55")]

WIDTH, HEIGHT = 176, 166
INPUT_SLOT = (72, 36)       # posicao do item (precisa bater com RecyclingStationMenu)
OUTPUT_SLOT = (129, 36)
ARROW = (95, 35, 24, 17)    # x, y, largura, altura (precisa bater com RecyclingStationScreen)
LEGEND_X, LEGEND_Y, LEGEND_STEP = 8, 24, 11


def panel(canvas):
    w, h = WIDTH, HEIGHT
    canvas.rect(0, 0, w, h, GUI_BG)
    # Contorno preto com cantos arredondados, como as janelas do Minecraft.
    canvas.rect(2, 0, w - 3, 1, GUI_EDGE)
    canvas.rect(3, h - 1, w - 2, h, GUI_EDGE)
    canvas.rect(0, 2, 1, h - 3, GUI_EDGE)
    canvas.rect(w - 1, 3, w, h - 2, GUI_EDGE)
    for x, y in ((1, 1), (w - 3, 1), (w - 2, 2), (1, h - 3), (2, h - 2), (w - 2, h - 3), (w - 3, h - 2)):
        canvas.set(x, y, GUI_EDGE)
    for x, y in ((0, 0), (1, 0), (0, 1), (w - 1, 0), (w - 2, 0), (w - 1, 1), (w - 1, 2),
                 (0, h - 1), (1, h - 1), (2, h - 1), (0, h - 2), (0, h - 3),
                 (w - 1, h - 1), (w - 2, h - 1), (w - 1, h - 2)):
        canvas.set(x, y, (0, 0, 0, 0))
    # Brilho e sombra internos.
    canvas.rect(2, 1, w - 3, 3, GUI_LIGHT)
    canvas.rect(1, 2, 3, h - 3, GUI_LIGHT)
    canvas.set(3, 3, GUI_LIGHT)
    canvas.rect(3, h - 3, w - 2, h - 1, GUI_SHADOW)
    canvas.rect(w - 3, 3, w - 1, h - 2, GUI_SHADOW)
    canvas.set(w - 4, h - 4, GUI_SHADOW)


def header(canvas):
    # Faixa verde do titulo (o texto e desenhado pelo codigo, centralizado).
    canvas.rect(4, 4, WIDTH - 4, 17, TRIM[2])
    canvas.rect(4, 4, WIDTH - 4, 5, TRIM[3])
    canvas.rect(4, 16, WIDTH - 4, 17, TRIM[1])
    for y in range(5, 16):
        canvas.set(4, y, TRIM[3])
        canvas.set(WIDTH - 5, y, TRIM[1])


def slot(canvas, item_x, item_y, size=18):
    x, y = item_x - 1 - (size - 18) // 2, item_y - 1 - (size - 18) // 2
    canvas.rect(x, y, x + size, y + size, SLOT_FILL)
    canvas.rect(x, y, x + size - 1, y + 1, SLOT_DARK)
    canvas.rect(x, y, x + 1, y + size - 1, SLOT_DARK)
    canvas.rect(x + 1, y + size - 1, x + size, y + size, GUI_LIGHT)
    canvas.rect(x + size - 1, y + 1, x + size, y + size, GUI_LIGHT)
    return x, y


def outline(canvas, x1, y1, x2, y2, outer, inner):
    """Moldura dupla ao redor de [x1, x2) x [y1, y2)."""
    for (ox, oy, ox2, oy2), color in (((x1 - 2, y1 - 2, x2 + 2, y2 + 2), outer), ((x1 - 1, y1 - 1, x2 + 1, y2 + 1), inner)):
        canvas.rect(ox, oy, ox2, oy + 1, color)
        canvas.rect(ox, oy2 - 1, ox2, oy2, color)
        canvas.rect(ox, oy, ox + 1, oy2, color)
        canvas.rect(ox2 - 1, oy, ox2, oy2, color)


def arrow_mask(w, h):
    mid = h // 2
    cells = set()
    head_start = w - 9
    for x in range(w):
        if x < head_start:
            for y in range(mid - 2, mid + 3):
                cells.add((x, y))
        else:
            half = 8 - (x - head_start)
            for y in range(mid - half, mid + half + 1):
                cells.add((x, y))
    return cells


def arrow(canvas, ox, oy, w, h, fill, edge):
    cells = arrow_mask(w, h)
    for x, y in cells:
        is_edge = any((x + dx, y + dy) not in cells for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        canvas.set(ox + x, oy + y, edge if is_edge else fill(x, y))


def legend(canvas):
    for i, shades in enumerate(BINS):
        x, y = LEGEND_X, LEGEND_Y + i * LEGEND_STEP
        canvas.rect(x, y, x + 9, y + 9, shades[0])
        canvas.rect(x + 1, y + 1, x + 8, y + 8, shades[1])
        canvas.rect(x + 1, y + 1, x + 8, y + 2, shades[2])
        canvas.rect(x + 1, y + 1, x + 2, y + 8, shades[2])


def build_gui_texture():
    canvas = Canvas(256, 256)
    panel(canvas)
    header(canvas)
    legend(canvas)

    # Entrada: slot normal com moldura verde.
    sx, sy = slot(canvas, *INPUT_SLOT)
    outline(canvas, sx, sy, sx + 18, sy + 18, TRIM[1], TRIM[3])

    # Saida: slot grande (como o resultado da fornalha) com moldura dourada.
    sx, sy = slot(canvas, *OUTPUT_SLOT, size=26)
    outline(canvas, sx, sy, sx + 26, sy + 26, GOLD[0], GOLD[2])

    # Seta vazia no fundo e seta cheia (verde) em u=176, v=0 para o progresso.
    ax, ay, aw, ah = ARROW
    arrow(canvas, ax, ay, aw, ah, lambda x, y: SLOT_FILL, GUI_SHADOW)
    arrow(canvas, 176, 0, aw, ah,
          lambda x, y: TRIM[3] if y < ah // 2 - 1 else TRIM[2] if y <= ah // 2 + 1 else TRIM[1], TRIM[0])

    # Inventario do jogador (mesmas posicoes do menu).
    for row in range(3):
        for col in range(9):
            slot(canvas, 8 + col * 18, 84 + row * 18)
    for col in range(9):
        slot(canvas, 8 + col * 18, 142)

    canvas.save(GUI_OUT)


if __name__ == "__main__":
    build_block_texture()
    build_gui_texture()
    print("Texturas geradas:")
    print(" ", BLOCK_OUT.relative_to(ROOT))
    print(" ", GUI_OUT.relative_to(ROOT))
