#!/usr/bin/env python3
"""Gera os ficheiros do repositório de extensões do MultiFontes para o Komikku.

Um app por fonte (13/12/2026, v1.6.5): o repositório lista 3 extensões —
MangaFlix, Manhastro e Animes Online — cada uma com a sua APK e o seu
package. Antes (até à 1.6.5) era uma só extensão com as 3 fontes numa APK.

Formato decodificado do repositório Keiyoushi (13/12/2026, a partir do
repo.json e do index.pb oficiais):
- repo.json: {"index_v2": "<base>/index.pb", "meta": {"name", "website",
  "signingKeyFingerprint": "<sha256 da chave, hex minúsculo, sem ':'>"}}
- index.pb: protobuf (gzip) — RepoIndex:
    1: name (str) | 2: short_name (str) | 3: signing_key_fingerprint (str)
    4: contact {1: website, 2: discord} | 5: icon URL (str)
    101: wrapper {repeated 1: RepoExtension}
  RepoExtension:
    1: name | 2: pkgName | 3: artifacts {1: apk URL, 2: icon URL}
    4: libVersion ("1.6") | 5: versionCode (varint) | 6: versionName
    7: rating (2 = como o MangaFlix, sem +18; 3 = +18)
    8 (repeated): source {1: id (varint), 2: name, 3: lang, 4: baseUrl}

Os ids das fontes são os ids reais em tempo de execução (ver BUILD.md,
secção "Ids das fontes (13/12/2026)"): MangaFlix e Manhastro usam os ids
das extensões oficiais do Keiyoushi, para as obras já guardadas com elas
continuarem a abrir; Animes Online usa o valor do generateId do Komikku.
NUNCA inventar ids (a 1.6.3 usou FNV-1a e a loja mostrava as fontes como
não instaladas mesmo com a APK instalada).

Uso:
    python3 scripts/build-repo.py [--base-url URL] [--apk-dir DIR]
Saída em repo/: repo.json, index.pb, icon.png e as 3 APKs.
"""
import argparse
import gzip
import hashlib
import json
import shutil
from pathlib import Path

HERE = Path(__file__).resolve().parent.parent
REPO_DIR = HERE / "repo"

NAME = "MultiFontes"
SHORT_NAME = "MF"
LIB_VERSION = "1.6"
# SHA-256 do certificado da keystore fixa (debug.keystore.b64), sem ':'.
# As 3 APKs são assinadas com a mesma chave, por isso o fingerprint é um só.
FINGERPRINT = "85ea1cafe66cc26e8b10b5224b5386a93d47b82cf35c5a97f56e5b153b85e93d"
WEBSITE = "https://github.com/hghit157/MULTIFONTES"

# (nome da extensão, package, ficheiro da APK, versionName, versionCode,
#  [(nome da fonte, lang, baseUrl, id em tempo de execução)])
# Packages próprios: NÃO são os das extensões oficiais do Keiyoushi
# (ex.: eu.kanade.tachiyomi.extension.pt.mangaflix) para não conflitar
# com elas se estiverem instaladas no mesmo celular.
EXTENSIONS = [
    (
        "Manga Flix",
        "eu.kanade.tachiyomi.extension.pt.multifontes.mangaflix",
        "mangaflix-v1.6.5.apk",
        "1.6.5",
        5,
        [("MangaFlix", "pt-BR", "https://mangaflix.net", 6813136769153267900)],
    ),
    (
        "Manhastro",
        "eu.kanade.tachiyomi.extension.pt.multifontes.manhastro",
        "manhastro-v1.6.5.apk",
        "1.6.5",
        5,
        [("Manhastro", "pt-BR", "https://manhastro.net", 5123733616022476906)],
    ),
    (
        "Animes Online",
        "eu.kanade.tachiyomi.extension.pt.multifontes.animesonline",
        "animesonline-v1.6.5.apk",
        "1.6.5",
        5,
        [("Animes Online", "pt-BR", "https://animesonline.io", 4343762178819753830)],
    ),
]


def varint(n: int) -> bytes:
    out = bytearray()
    while True:
        b = n & 0x7F
        n >>= 7
        if n:
            out.append(b | 0x80)
        else:
            out.append(b)
            return bytes(out)


def field_varint(num: int, value: int) -> bytes:
    return varint((num << 3) | 0) + varint(value)


def field_bytes(num: int, payload: bytes) -> bytes:
    return varint((num << 3) | 2) + varint(len(payload)) + payload


def field_str(num: int, value: str) -> bytes:
    return field_bytes(num, value.encode("utf-8"))


def build_index_pb(base_url: str) -> bytes:
    icon_url = f"{base_url}/icon.png"

    wrapper = bytearray()
    for name, pkg, apk_file, version_name, version_code, sources in EXTENSIONS:
        ext = bytearray()
        ext += field_str(1, name)
        ext += field_str(2, pkg)
        artifacts = field_str(1, f"{base_url}/{apk_file}") + field_str(2, icon_url)
        ext += field_bytes(3, artifacts)
        ext += field_str(4, LIB_VERSION)
        ext += field_varint(5, version_code)
        ext += field_str(6, version_name)
        ext += field_varint(7, 2)  # como o MangaFlix (sem +18)
        for src_name, lang, base, source_id in sources:
            src = field_varint(1, source_id)
            src += field_str(2, src_name)
            src += field_str(3, lang)
            src += field_str(4, base)
            ext += field_bytes(8, src)
        wrapper += field_bytes(1, bytes(ext))

    contact = field_str(1, WEBSITE)
    index = bytearray()
    index += field_str(1, NAME)
    index += field_str(2, SHORT_NAME)
    index += field_str(3, FINGERPRINT)
    index += field_bytes(4, contact)
    index += field_str(5, icon_url)
    index += field_bytes(101, bytes(wrapper))
    return gzip.compress(bytes(index), compresslevel=9, mtime=0)


def build_icon(path: Path) -> None:
    from PIL import Image, ImageDraw, ImageFont

    img = Image.new("RGB", (192, 192), (24, 24, 32))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([8, 8, 184, 184], radius=36, fill=(88, 60, 220))
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 72)
    except OSError:
        font = ImageFont.load_default()
    d.text((96, 96), "MF", font=font, fill="white", anchor="mm")
    img.save(path, "PNG")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--base-url",
                    default="https://raw.githubusercontent.com/hghit157/MULTIFONTES/main/repo")
    ap.add_argument("--apk-dir",
                    default=str(Path.home() / "workspace"),
                    help="pasta com as 3 APKs (mangaflix-v1.6.5.apk, "
                         "manhastro-v1.6.5.apk, animesonline-v1.6.5.apk)")
    args = ap.parse_args()
    apk_dir = Path(args.apk_dir)

    REPO_DIR.mkdir(exist_ok=True)
    repo_json = {
        "index_v2": f"{args.base_url}/index.pb",
        "meta": {
            "name": NAME,
            "website": WEBSITE,
            "signingKeyFingerprint": FINGERPRINT,
        },
    }
    (REPO_DIR / "repo.json").write_text(json.dumps(repo_json, indent=2) + "\n", encoding="utf-8")
    (REPO_DIR / "index.pb").write_bytes(build_index_pb(args.base_url))
    build_icon(REPO_DIR / "icon.png")
    for _name, _pkg, apk_file, _vn, _vc, _sources in EXTENSIONS:
        src = apk_dir / apk_file
        shutil.copyfile(src, REPO_DIR / apk_file)
        print(apk_file, "sha256:",
              hashlib.sha256((REPO_DIR / apk_file).read_bytes()).hexdigest())
    print("repo.json, index.pb, icon.png e as 3 APKs em", REPO_DIR)
    print("base:", args.base_url)


if __name__ == "__main__":
    main()
