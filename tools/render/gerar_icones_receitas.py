"""Gera os icones usados na secao de receitas da pagina (docs/img/receitas/).

Uso: python tools/render/gerar_icones_receitas.py [caminho/do/client-extra.jar]

- Blocos do mod: renderizados em vista isometrica a partir dos modelos do proprio mod.
- Itens e blocos do Minecraft: texturas originais lidas do client-extra.jar do 1.20.1 que o
  ForgeGradle baixa para ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/
  (basta ter rodado o projeto uma vez). Os blocos sao renderizados com o modelo vanilla.
"""
import json
import shutil
import sys
import zipfile
from pathlib import Path

import render_isometrico
from render_isometrico import ROOT, ASSETS, read_png, render, render_model

OUT = ROOT / "docs/img/receitas"
DEFAULT_JAR = Path.home() / ".gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar"

# Itens do Minecraft copiados como estao (16x16): nome do arquivo na pagina -> textura vanilla.
VANILLA_ITEMS = {
    "papel": "item/paper",
    "pepita_ferro": "item/iron_nugget",
    "quartzo": "item/quartz",
    "frasco_vidro": "item/glass_bottle",
}
# Blocos do Minecraft renderizados em 3D: nome do arquivo na pagina -> modelo vanilla.
VANILLA_BLOCKS = {
    "bancada": "crafting_table",
    "pedregulho": "cobblestone",
}
CUBE_FACES = ("north", "south", "east", "west", "up", "down")


def vanilla_block_model(jar, name):
    """Monta um cubo com as texturas do modelo vanilla (parents block/cube ou block/cube_all)."""
    model = json.loads(jar.read(f"assets/minecraft/models/block/{name}.json"))
    refs = model["textures"]
    textures, faces = {}, {}
    for face in CUBE_FACES:
        ref = refs.get(face, refs.get("all"))
        key = ref.split(":")[-1]
        if key not in textures:
            textures[key] = read_png(jar.read(f"assets/minecraft/textures/{key}.png"))
        faces[face] = {"uv": [0, 0, 16, 16], "texture": "#" + key}
    return {"elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]}, textures


def main():
    jar_path = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_JAR
    if not jar_path.exists():
        sys.exit(f"client-extra.jar nao encontrado em {jar_path}. Rode o projeto uma vez com o Gradle.")
    OUT.mkdir(parents=True, exist_ok=True)

    render_isometrico.OUT = OUT
    render("crushed_metal_can_block", "bloco_latas.png", size=96)

    with zipfile.ZipFile(jar_path) as jar:
        for out_name, texture in VANILLA_ITEMS.items():
            (OUT / f"{out_name}.png").write_bytes(jar.read(f"assets/minecraft/textures/{texture}.png"))
            print("copiado", texture)
        for out_name, block in VANILLA_BLOCKS.items():
            model, textures = vanilla_block_model(jar, block)
            render_model(model, textures, OUT / f"{out_name}.png", size=96)

    for piece in ("cardboard_helmet", "cardboard_leggings", "cardboard_boots"):
        shutil.copy(ASSETS / f"textures/item/{piece}.png", ROOT / f"docs/img/{piece}.png")
        print("copiado", piece)


if __name__ == "__main__":
    main()
