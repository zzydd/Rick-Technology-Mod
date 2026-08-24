from __future__ import annotations

import argparse
import binascii
import struct
import zlib
from pathlib import Path


PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def parse_color(value: str) -> tuple[int, int, int]:
    color = value.removeprefix("#")
    if len(color) != 6:
        raise argparse.ArgumentTypeError("颜色必须使用 RRGGBB 或 #RRGGBB 格式")
    try:
        return tuple(int(color[index:index + 2], 16) for index in (0, 2, 4))
    except ValueError as exception:
        raise argparse.ArgumentTypeError("颜色包含非十六进制字符") from exception


def paeth_predictor(left: int, above: int, upper_left: int) -> int:
    prediction = left + above - upper_left
    left_distance = abs(prediction - left)
    above_distance = abs(prediction - above)
    upper_left_distance = abs(prediction - upper_left)
    if left_distance <= above_distance and left_distance <= upper_left_distance:
        return left
    if above_distance <= upper_left_distance:
        return above
    return upper_left


def unfilter_scanlines(data: bytes, width: int, height: int) -> list[bytearray]:
    bytes_per_pixel = 4
    stride = width * bytes_per_pixel
    rows: list[bytearray] = []
    offset = 0

    for _ in range(height):
        filter_type = data[offset]
        offset += 1
        encoded = data[offset:offset + stride]
        offset += stride
        previous = rows[-1] if rows else bytearray(stride)
        decoded = bytearray(stride)

        for index, value in enumerate(encoded):
            left = decoded[index - bytes_per_pixel] if index >= bytes_per_pixel else 0
            above = previous[index]
            upper_left = previous[index - bytes_per_pixel] if index >= bytes_per_pixel else 0
            if filter_type == 0:
                decoded[index] = value
            elif filter_type == 1:
                decoded[index] = (value + left) & 0xFF
            elif filter_type == 2:
                decoded[index] = (value + above) & 0xFF
            elif filter_type == 3:
                decoded[index] = (value + ((left + above) // 2)) & 0xFF
            elif filter_type == 4:
                decoded[index] = (value + paeth_predictor(left, above, upper_left)) & 0xFF
            else:
                raise ValueError(f"不支持的 PNG 过滤器：{filter_type}")
        rows.append(decoded)

    if offset != len(data):
        raise ValueError("PNG 解压数据长度与图像尺寸不匹配")
    return rows


def png_chunk(chunk_type: bytes, payload: bytes) -> bytes:
    checksum = binascii.crc32(chunk_type)
    checksum = binascii.crc32(payload, checksum) & 0xFFFFFFFF
    return struct.pack(">I", len(payload)) + chunk_type + payload + struct.pack(">I", checksum)


def tint_portal_texture(
        source: Path,
        destination: Path,
        tint: tuple[int, int, int],
        circular_mask: bool,
) -> None:
    raw = source.read_bytes()
    if not raw.startswith(PNG_SIGNATURE):
        raise ValueError(f"不是有效的 PNG 文件：{source}")

    offset = len(PNG_SIGNATURE)
    width = height = 0
    idat_parts: list[bytes] = []
    while offset < len(raw):
        length = struct.unpack_from(">I", raw, offset)[0]
        chunk_type = raw[offset + 4:offset + 8]
        payload = raw[offset + 8:offset + 8 + length]
        offset += 12 + length
        if chunk_type == b"IHDR":
            width, height, bit_depth, color_type, compression, filtering, interlace = struct.unpack(
                ">IIBBBBB", payload
            )
            if (bit_depth, color_type, compression, filtering, interlace) != (8, 6, 0, 0, 0):
                raise ValueError("工具仅支持 8 位、RGBA、非隔行 PNG")
        elif chunk_type == b"IDAT":
            idat_parts.append(payload)
        elif chunk_type == b"IEND":
            break

    rows = unfilter_scanlines(zlib.decompress(b"".join(idat_parts)), width, height)
    center_x = (width - 1) / 2.0
    center_y = (height - 1) / 2.0
    radius_squared = (min(width, height) / 2.0) ** 2
    for y, row in enumerate(rows):
        for index in range(0, len(row), 4):
            x = index // 4
            row[index] = (row[index] * tint[0] + 127) // 255
            row[index + 1] = (row[index + 1] * tint[1] + 127) // 255
            row[index + 2] = (row[index + 2] * tint[2] + 127) // 255
            if circular_mask and (x - center_x) ** 2 + (y - center_y) ** 2 > radius_squared:
                row[index + 3] = 0

    # 使用无过滤扫描线写回，保证结果完全可复现并保留原始 Alpha。
    image_data = b"".join(b"\x00" + bytes(row) for row in rows)
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_bytes(
        PNG_SIGNATURE
        + png_chunk(b"IHDR", ihdr)
        + png_chunk(b"IDAT", zlib.compress(image_data, level=9))
        + png_chunk(b"IEND", b"")
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="按游戏运行时颜色为传送门灰度纹理乘色")
    parser.add_argument("source", type=Path)
    parser.add_argument("destination", type=Path)
    parser.add_argument("color", type=parse_color)
    parser.add_argument(
        "--circular-mask",
        action="store_true",
        help="复现游戏正圆门面网格，将圆外像素设为透明",
    )
    arguments = parser.parse_args()
    tint_portal_texture(arguments.source, arguments.destination, arguments.color, arguments.circular_mask)


if __name__ == "__main__":
    main()
