"""Converte para 384 blocos (altura vanilla 1.21) os chunks do overworld de um save que foram
gerados com o Lithosphere (dimension_type overworld com height 576, min_y -64).

Existe porque o Lithosphere saiu do pack em 2026-12-14 e o Terralith usa a altura vanilla (384,
ver `data/minecraft/worldgen/noise_settings/overworld.json` do Terralith). Chunk gerado a 576
guarda 36 secoes, heightmaps de 43 longs (10 bits por valor) e PostProcessing com 36 entradas;
com 384 o jogo espera 24 secoes, heightmaps de 37 longs (9 bits) e PostProcessing com 24.

O script so mexe em chunk com cara de 576. Se alguma secao acima de Y=19 tiver bloco, ele para e
nao grava aquele chunk (nao joga bloco fora sem aviso). Secao vazia acima de 319 e descartada,
heightmap e repacotado mantendo os mesmos valores, `PostProcessing` e cortado em 24 entradas e
block_entity/block_tick/fluid_tick acima de 319 sao descartados (nao deve haver nenhum).

Uso: python3 height_576_to_384.py "saves/Solito solamente" [--dry]
"""
import sys, os, zlib, struct, glob

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from nbtmini import NBTReader, read_region_chunk
from regen_chunks import rewrite, _enc_str, _enc_payload

TOP_SECTION = 19       # ultima secao valida em 384 (Y -4..19)
TOP_Y = TOP_SECTION * 16 + 15
OLD_TOP_SECTION = 31   # ultima secao do Lithosphere (576, Y -4..31)


def unpack(vals, bits, n=256):
    per = 64 // bits
    mask = (1 << bits) - 1
    out = []
    for v in vals:
        for k in range(per):
            out.append((v >> (k * bits)) & mask)
    return out[:n]


def pack(vals, bits):
    per = 64 // bits
    out = []
    for i in range(0, len(vals), per):
        v = 0
        for k, x in enumerate(vals[i:i + per]):
            v |= x << (k * bits)
        if v >= 1 << 63:
            v -= 1 << 64
        out.append(v)
    return out


def _sections(d):
    return d.get('sections', (9, (10, [])))[1][1]


def _nonair(pal):
    return [e for e in pal if e.get('Name', (8, 'minecraft:air'))[1] != 'minecraft:air']


def convert(root):
    """Devolve (root_convertido, relatorio) ou (None, motivo) se nao precisa/seria perda."""
    d = root
    secs = _sections(d)
    hm = d.get('Heightmaps')
    pp = d.get('PostProcessing')
    old = False
    for s in secs:
        if s.get('Y', (1, 0))[1] > TOP_SECTION:
            old = True
    if hm and any(len(v[1]) == 43 for _, v in hm[1].items()):
        old = True
    if pp and len(pp[1][1]) > 24:
        old = True
    if not old:
        return None, 'ja em 384'
    for s in secs:
        y = s.get('Y', (1, 0))[1]
        pal = s.get('block_states', (10, {}))[1].get('palette', (9, (10, [])))[1][1]
        if y > TOP_SECTION and _nonair(pal):
            return None, 'bloco acima de Y=%d (secao %d)' % (TOP_Y, y)
    out = dict(d)
    out['sections'] = (9, (10, [s for s in secs if s.get('Y', (1, 0))[1] <= TOP_SECTION]))
    if hm:
        nh = {}
        for k, (tid, arr) in hm[1].items():
            if len(arr) == 43:
                vals = unpack(arr, 10)
                mx = max(vals)
                if mx > 511:
                    return None, 'heightmap %s com valor %d (nao cabe em 9 bits)' % (k, mx)
                nh[k] = (tid, pack(vals, 9))
            else:
                nh[k] = (tid, arr)
        out['Heightmaps'] = (10, nh)
    if pp:
        out['PostProcessing'] = (9, (pp[1][0], pp[1][1][:24]))
    dropped = 0
    for key in ('block_entities', 'block_ticks', 'fluid_ticks'):
        if key in d:
            tid, items = d[key][1]
            keep = [e for e in items if e.get('y', (3, 0))[1] <= TOP_Y]
            dropped += len(items) - len(keep)
            if len(keep) != len(items):
                out[key] = (9, (10, keep))
    return out, 'secoes %d->%d, entidades acima de %d descartadas=%d' % (len(secs), len(out['sections'][1][1]), TOP_Y, dropped)


def main():
    save = sys.argv[1]
    dry = '--dry' in sys.argv
    if not os.path.isdir(save):
        save = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), save)
    total = conv = same = bad = 0
    for path in sorted(glob.glob(os.path.join(save, 'region', '*.mca'))):
        raw = open(path, 'rb').read()
        if len(raw) < 8192:
            continue
        rx, rz = map(int, os.path.basename(path).split('.')[1:3])
        repl, drop = {}, set()
        for i in range(1024):
            loc = struct.unpack('>I', raw[4 * i:4 * i + 4])[0]
            if not loc:
                continue
            off, ln = (loc >> 8) * 4096, (loc & 255) * 4096
            cx, cz = rx * 32 + i % 32, rz * 32 + i // 32
            total += 1
            name, tid, root = NBTReader(zlib.decompress(raw[off + 5:off + 4 + ln])).read_tag()
            new, msg = convert(root)
            if new is None:
                if msg.startswith('bloco') or msg.startswith('heightmap'):
                    bad += 1
                    print('AVISO %d,%d: %s (chunk mantido como esta)' % (cx, cz, msg))
                else:
                    same += 1
                continue
            # round-trip: reencoda e le de volta antes de gravar
            comp = zlib.compress(bytes([tid]) + _enc_str(name or '') + _enc_payload(tid, new))
            blob = struct.pack('>I', len(comp) + 1) + bytes([2]) + comp
            back = NBTReader(zlib.decompress(blob[5:])).read_tag()
            if back != (name, tid, new):
                bad += 1
                print('AVISO %d,%d: round-trip NBT falhou (chunk mantido como esta)' % (cx, cz))
                continue
            conv += 1
            repl[i] = blob
            print((' [dry] ' if dry else ' ') + '%d,%d: %s' % (cx, cz, msg))
        if repl and not dry:
            rewrite(path, raw, drop, repl)
    print(('dry: ' if dry else '') + 'chunks=%d convertidos=%d ja_384=%d problemas=%d' % (total, conv, same, bad))


if __name__ == '__main__':
    main()
