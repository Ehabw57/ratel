import struct
import zlib
import os

def woff_to_ttf(woff_file, ttf_file):
    with open(woff_file, 'rb') as f:
        data = f.read()

    magic, flavor, length, numTables, reserved, totalSfntSize, majorVersion, minorVersion, metaOffset, metaLength, metaOrigLength, privOffset, privLength = struct.unpack('>4sL10L', data[:44])
    if magic != b'wOFF':
        raise ValueError("Not a valid WOFF file")

    entrySelector = 0
    searchRange = 1
    while (1 << (entrySelector + 1)) <= numTables:
        entrySelector += 1
    searchRange = (1 << entrySelector) * 16
    rangeShift = (numTables * 16) - searchRange

    sfnt_header = struct.pack('>4sHHHH', flavor, numTables, searchRange, entrySelector, rangeShift)

    tables = []
    offset = 44
    for i in range(numTables):
        tag, origOffset, compLen, origLen, checksum = struct.unpack('>4s4L', data[offset:offset+20])
        tables.append({
            'tag': tag,
            'origOffset': origOffset,
            'compLen': compLen,
            'origLen': origLen,
            'checksum': checksum,
            'data': data[offset+20:offset+20+compLen] if compLen < origLen else data[origOffset:origOffset+origLen]
        })
        offset += 20

    tables.sort(key=lambda x: x['tag'])

    sfnt_table_dir = b''
    current_offset = 12 + (numTables * 16)
    
    def pad4(n):
        return (n + 3) & ~3

    table_records = []
    table_bodies = b''
    
    for t in tables:
        comp_data = t['data']
        if len(comp_data) < t['origLen']:
            table_data = zlib.decompress(comp_data)
        else:
            table_data = comp_data

        padded_data = table_data + b'\x00' * (pad4(len(table_data)) - len(table_data))
        
        table_records.append({
            'tag': t['tag'],
            'checksum': t['checksum'],
            'offset': current_offset,
            'length': t['origLen'],
            'data': padded_data
        })
        current_offset += len(padded_data)

    for r in table_records:
        sfnt_table_dir += struct.pack('>4sLLL', r['tag'], r['checksum'], r['offset'], r['length'])
        table_bodies += r['data']

    sfnt_file = sfnt_header + sfnt_table_dir + table_bodies
    
    os.makedirs(os.path.dirname(ttf_file), exist_ok=True)
    with open(ttf_file, 'wb') as f:
        f.write(sfnt_file)
    print(f"Successfully converted {woff_file} to {ttf_file}")

try:
    woff_to_ttf("SurahNames.woff", "app/src/main/res/font/surah_names.ttf")
    woff_to_ttf("Uthmanic.woff", "app/src/main/res/font/uthmanic.ttf")
except Exception as e:
    print(f"Conversion error: {e}")
