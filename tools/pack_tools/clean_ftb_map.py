"""Erase from the FTB Chunks map (overworld) every chunk that a regen did not keep, so the map stops showing
terrain that no longer exists. The erased part goes back to "never explored". Waypoints and claims are not touched.
The game MUST be closed: it holds the map in memory and writes it back.

regen_chunks.py calls clean_map() by itself. The command line is for a save that was already regenerated:
  python3 tools/pack_tools/clean_ftb_map.py "saves/<save>" --kept <file> --before 2026-12-25T18:51:00 [--dry]
  --kept    output of regen_chunks.py --dry on the backup of that regen ("preserva chunk (x,z)" lines)
  --before  time of the regen: what the player mapped after it is already the new terrain and stays

Format (ftb-chunks 2101.1.23, MapDimension / MapRegionData), in local/ftbchunks/data/<ftbteams id>/minecraft_overworld:
  dimension.regions  zlib: byte 0, byte 1, short count, then (byte rx, byte rz) per region
  XXXXX-ZZZZZ.zip    region + 60000 in hex; chunks.dat = byte 0, byte 3, short count, then per chunk
                     (byte version, byte x, byte z, long modified in ms); five 512x512 PNGs, one pixel per block
"""
import datetime, glob, io, os, re, struct, subprocess, sys, time, zipfile, zlib
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from regen_continuity import is_plot

OFFSET = 60000
RECORD = struct.Struct('>BBBq')
# Height -32767 (0x8001) in the alpha and red bytes is how the mod marks a pixel never mapped
BLANK = {'data.png': (1, 0, 0, 128), 'blocks.png': (0, 0, 0), 'foliage.png': (0, 0, 0),
         'grass.png': (0, 0, 0), 'water.png': (0, 0, 0)}


def instance_of(save):
    return os.path.dirname(os.path.dirname(os.path.abspath(save)))


def require_game_closed(save):
    inst = os.path.basename(instance_of(save))
    out = subprocess.run(['pgrep', '-af', 'java'], capture_output=True, text=True).stdout
    if any('--gameDir' in line and '/%s' % inst in line for line in out.splitlines()):
        sys.exit('ABORTADO: o jogo esta aberto (%s). Nada foi alterado; feche o jogo e rode de novo.' % inst)


def world_id(save):
    path = os.path.join(save, 'ftbteams', 'ftbteams.snbt')
    if not os.path.isfile(path):
        return None
    with open(path, encoding='utf-8') as f:
        m = re.search(r'\bid:\s*"([0-9a-f-]{36})"', f.read())
    return m.group(1) if m else None


def map_dir(save):
    """Folder of the save's overworld map, or None when there is no map that belongs only to this save."""
    wid = world_id(save)
    path = wid and os.path.join(instance_of(save), 'local', 'ftbchunks', 'data', wid, 'minecraft_overworld')
    if not path or not os.path.isdir(path):
        print('mapa FTB: este save nao tem mapa nesta instancia, nada a limpar')
        return None
    parent = os.path.dirname(os.path.abspath(save))
    twins = [d for d in sorted(os.listdir(parent))
             if d != os.path.basename(os.path.abspath(save)) and world_id(os.path.join(parent, d)) == wid]
    if twins:  # a copied save keeps the id, and the mod uses one map for both
        print('mapa FTB: NAO limpo, o mapa tambem e usado por', ', '.join(twins))
        return None
    return path


def clean_region(path, keep, before):
    """(new bytes, erased, left): bytes is None when nothing changes or when no chunk is left."""
    rx, rz = (int(p, 16) - OFFSET for p in os.path.basename(path)[:-4].split('-'))
    with zipfile.ZipFile(path) as z:
        files = {n: z.read(n) for n in z.namelist()}
    raw = files['chunks.dat']
    version, count = struct.unpack('>HH', raw[:4])
    if version != 3 or len(raw) != 4 + count * RECORD.size or set(files) != set(BLANK) | {'chunks.dat'}:
        sys.exit('ABORTADO: formato de mapa desconhecido em %s. Mapa nao alterado.' % path)
    left, erased = [], []
    for rec in RECORD.iter_unpack(raw[4:]):
        _, x, z_, modified = rec
        chunk = (rx * 32 + x, rz * 32 + z_)
        # Contraption plots (Sable) are not terrain, and no regen deletes them
        stale = chunk not in keep and not is_plot(chunk) and (before is None or modified < before)
        (erased if stale else left).append(rec)
    if not erased or not left:
        return None, len(erased), len(left)
    files['chunks.dat'] = struct.pack('>HH', version, len(left)) + b''.join(RECORD.pack(*r) for r in left)
    for name, blank in BLANK.items():
        im = Image.open(io.BytesIO(files[name]))
        im.load()
        if im.size != (512, 512) or im.mode != ('RGBA' if len(blank) == 4 else 'RGB'):
            sys.exit('ABORTADO: imagem inesperada %s em %s. Mapa nao alterado.' % (name, path))
        for _, x, z_, _ in erased:
            im.paste(blank, (x * 16, z_ * 16, x * 16 + 16, z_ * 16 + 16))
        buf = io.BytesIO()
        im.save(buf, 'PNG')
        files[name] = buf.getvalue()
    out = io.BytesIO()
    with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
        for name, data in files.items():
            z.writestr(name, data)
    return out.getvalue(), len(erased), len(left)


def without_regions(index, gone):
    raw = zlib.decompress(index)
    head, count = struct.unpack('>HH', raw[:4])
    if head != 1 or len(raw) != 4 + 2 * count:
        sys.exit('ABORTADO: formato desconhecido em dimension.regions. Mapa nao alterado.')
    left = [r for r in struct.iter_unpack('>bb', raw[4:]) if r not in gone]
    return zlib.compress(struct.pack('>HH', head, len(left)) + b''.join(struct.pack('>bb', *r) for r in left))


def write(path, data):
    with open(path + '.tmp', 'wb') as f:
        f.write(data)
    os.replace(path + '.tmp', path)


def clean_map(save, keep, dry, before=None):
    """keep: set of (cx, cz) that stays. before: ms; map chunks modified at or after it also stay."""
    folder = map_dir(save)
    if not folder:
        return
    changed, gone, erased, left = {}, {}, 0, 0
    for path in sorted(glob.glob(os.path.join(folder, '*.zip'))):
        data, e, k = clean_region(path, keep, before)
        erased, left = erased + e, left + k
        if data:
            changed[path] = data
        elif e:
            gone[tuple(int(p, 16) - OFFSET for p in os.path.basename(path)[:-4].split('-'))] = path
    index = os.path.join(folder, 'dimension.regions')
    if gone and os.path.isfile(index):
        with open(index, 'rb') as f:
            changed[index] = without_regions(f.read(), gone)
    print(('[dry] ' if dry else '') + f'mapa FTB: chunks_mantidos={left} chunks_apagados={erased}',
          f'regioes_alteradas={sum(p != index for p in changed)} regioes_removidas={len(gone)}')
    if dry or not erased:
        return
    require_game_closed(save)
    backup = os.path.abspath(save) + time.strftime(' mapa-ftb backup-antes-limpeza-1.21.1-%Y-%m-%d_%H-%M-%S.zip')
    root = instance_of(save)  # paths inside the zip start at the instance root
    with zipfile.ZipFile(backup, 'x', zipfile.ZIP_DEFLATED) as z:
        for path in [*changed, *gone.values()]:
            z.write(path, os.path.relpath(path, root))
    with zipfile.ZipFile(backup) as z:
        if z.testzip():
            sys.exit('ABORTADO: backup do mapa corrompido. Mapa nao alterado.')
    print('mapa FTB: backup em', backup)
    for path, data in changed.items():
        write(path, data)
    for path in gone.values():
        os.remove(path)


def main():
    args = sys.argv[1:]
    save, dry = args[0], '--dry' in args
    if not dry:
        require_game_closed(save)
    with open(args[args.index('--kept') + 1], encoding='utf-8') as f:
        keep = {(int(x), int(z)) for x, z in re.findall(r'preserva chunk \((-?\d+),(-?\d+)\)', f.read())}
    if not keep:
        sys.exit('ABORTADO: a lista de chunks mantidos esta vazia.')
    before = datetime.datetime.fromisoformat(args[args.index('--before') + 1]).timestamp() * 1000
    clean_map(save, keep, dry, before)


if __name__ == '__main__':
    main()
