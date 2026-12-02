"""Store the signed resource edition as a small delta against the publisher's APK."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import struct
from zipfile import ZIP_DEFLATED, ZipFile
import zlib


def sha(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def payload_offset(stream, entry):
    stream.seek(entry.header_offset + 26)
    name_size, extra_size = struct.unpack('<HH', stream.read(4))
    return entry.header_offset + 30 + name_size + extra_size


def raw_payload(stream, entry):
    stream.seek(payload_offset(stream, entry))
    return stream.read(entry.compress_size)


def deflated(data):
    compressor = zlib.compressobj(6, zlib.DEFLATED, -15)
    return compressor.compress(data) + compressor.flush()


def pack(base, signed, delta):
    parts = []
    literals = io.BytesIO()
    with base.open('rb') as original, signed.open('rb') as output:
        with ZipFile(base) as src, ZipFile(signed) as target:
            pos = 0
            for entry in sorted(target.infolist(), key=lambda e: e.header_offset):
                start = payload_offset(output, entry)
                output.seek(pos)
                literals.write(output.read(start - pos))
                payload = output.read(entry.compress_size)
                name = entry.filename
                mode = 'literal'
                if name in src.NameToInfo:
                    old = src.getinfo(name)
                    if old.CRC == entry.CRC and old.file_size == entry.file_size:
                        if old.compress_size == entry.compress_size and raw_payload(original, old) == payload:
                            mode = 'original'
                        elif entry.compress_type == ZIP_DEFLATED and deflated(src.read(name)) == payload:
                            mode = 'deflate'
                if mode == 'literal':
                    literals.write(payload)
                parts.append([name, start - pos, mode, entry.compress_size])
                pos = start + entry.compress_size
            output.seek(pos)
            literals.write(output.read())
    with ZipFile(delta, 'w', compression=ZIP_DEFLATED) as result:
        result.writestr('metadata.json', json.dumps({'base': sha(base), 'signed': sha(signed), 'parts': parts}, separators=(',', ':')))
        result.writestr('data', literals.getvalue())


def restore(base, signed, delta):
    with ZipFile(delta) as package, ZipFile(base) as src, base.open('rb') as original:
        recipe = json.loads(package.read('metadata.json'))
        if sha(base) != recipe['base']:
            raise ValueError('The base APK differs from the original release')
        with package.open('data') as literals, signed.open('xb') as dest:
            for name, prefix, mode, size in recipe['parts']:
                dest.write(literals.read(prefix))
                if mode == 'original':
                    data = raw_payload(original, src.getinfo(name))
                elif mode == 'deflate':
                    data = deflated(src.read(name))
                elif mode == 'literal':
                    data = literals.read(size)
                else:
                    raise ValueError(f'Unsupported entry mode {mode}')
                if len(data) != size:
                    raise ValueError(f'Compressed size mismatch for {name} (zlib {zlib.ZLIB_RUNTIME_VERSION})')
                dest.write(data)
            dest.write(literals.read())
    if sha(signed) != recipe['signed']:
        raise ValueError('Restored APK differs from the signed release')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', choices=['pack', 'restore'])
    for key in ('base', 'signed', 'delta'):
        parser.add_argument(key, type=Path)
    args = parser.parse_args()
    action = pack if args.action == 'pack' else restore
    action(args.base, args.signed, args.delta)
