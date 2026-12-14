import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:image/image.dart' as img;

import '../models/scan_page.dart';
import 'storage.dart';

// معالجة الصور تتم في خيط منفصل حتى لا تتجمد الواجهة
class Imaging {
  static Future<void> render(String docId, ScanPage page) async {
    final rel = await Storage.i.newPath(docId);
    final s = Storage.i;

    await compute(_render, <String, Object>{
      'src': s.file(page.original).path,
      'dst': s.file(rel).path,
      'filter': page.filter.name,
      'turns': page.turns,
      'stamps': [
        for (final st in page.stamps)
          {'path': s.file(st.path).path, 'spot': st.spot.name, 'scale': st.scale},
      ],
    });

    final old = page.output;
    page.output = rel;
    if (old != page.original) {
      final f = s.file(old);
      if (await f.exists()) await f.delete();
    }
  }

  // البطاقة أو الجواز على صفحة A4
  static Future<String> composeA4(String docId, List<String> sides) async {
    final rel = await Storage.i.newPath(docId);
    await compute(_compose, <String, Object>{
      'sides': sides,
      'dst': Storage.i.file(rel).path,
    });
    return rel;
  }
}

const _maxSide = 2400;

Future<void> _render(Map<String, Object> a) async {
  var im = img.decodeImage(await File(a['src']! as String).readAsBytes());
  if (im == null) throw const FormatException('صورة غير صالحة');

  im = img.bakeOrientation(im);
  if (im.width > _maxSide || im.height > _maxSide) {
    im = im.width >= im.height
        ? img.copyResize(im, width: _maxSide)
        : img.copyResize(im, height: _maxSide);
  }

  final turns = (a['turns']! as int) % 4;
  if (turns != 0) im = img.copyRotate(im, angle: 90 * turns);

  im = _filter(im, PageFilter.values.byName(a['filter']! as String));

  for (final raw in a['stamps']! as List) {
    final st = Map<String, Object>.from(raw as Map);
    final mark = img.decodeImage(await File(st['path']! as String).readAsBytes());
    if (mark == null) continue;
    _stamp(im, mark, StampSpot.values.byName(st['spot']! as String), st['scale']! as double);
  }

  await File(a['dst']! as String).writeAsBytes(img.encodeJpg(im, quality: 90), flush: true);
}

img.Image _filter(img.Image im, PageFilter f) {
  switch (f) {
    case PageFilter.original:
      return im;
    case PageFilter.enhanced:
      return img.adjustColor(im, contrast: 1.22, brightness: 1.06, saturation: 1.08);
    case PageFilter.gray:
      return _flatten(im, threshold: null);
    case PageFilter.mono:
      return _flatten(im, threshold: 172);
    case PageFilter.vivid:
      return img.adjustColor(im, contrast: 1.3, saturation: 1.45, brightness: 1.04);
  }
}

// إزالة الظلال: تقسيم كل بكسل على خلفية مموّهة
img.Image _flatten(img.Image src, {int? threshold}) {
  final g = img.grayscale(img.Image.from(src));
  final w = (g.width / 8).round().clamp(1, g.width);
  final bg = img.copyResize(
    img.gaussianBlur(img.copyResize(g, width: w), radius: 6),
    width: g.width,
    height: g.height,
  );

  for (final px in g) {
    final b = bg.getPixel(px.x, px.y).r;
    var v = (px.r / (b <= 0 ? 1 : b) * 255).clamp(0, 255).toInt();
    if (threshold != null) v = v < threshold ? 0 : 255;
    px
      ..r = v
      ..g = v
      ..b = v;
  }
  return g;
}

void _stamp(img.Image page, img.Image mark, StampSpot spot, double scale) {
  final width = (page.width * scale).round();
  final sized = img.copyResize(mark, width: width);
  final margin = (page.width * 0.05).round();
  final y = page.height - sized.height - (margin * 1.4).round();

  final x = switch (spot) {
    StampSpot.bottomRight => page.width - sized.width - margin,
    StampSpot.bottomCenter => (page.width - sized.width) ~/ 2,
    StampSpot.bottomLeft => margin,
  };

  img.compositeImage(page, sized, dstX: x, dstY: y);
}

// A4 بدقة 200
Future<void> _compose(Map<String, Object> a) async {
  const pageW = 1654, pageH = 2339;
  final canvas = img.Image(width: pageW, height: pageH);
  img.fill(canvas, color: img.ColorRgb8(255, 255, 255));

  final sides = (a['sides']! as List).cast<String>();
  final cardW = sides.length > 1 ? 1100 : 1300;
  var top = 180;

  for (final path in sides) {
    final raw = img.decodeImage(await File(path).readAsBytes());
    if (raw == null) continue;
    var side = img.bakeOrientation(raw);
    // البطاقة دائماً أفقية
    if (sides.length > 1 && side.height > side.width) side = img.copyRotate(side, angle: 90);
    side = img.copyResize(side, width: cardW);
    img.compositeImage(canvas, side, dstX: (pageW - cardW) ~/ 2, dstY: top);
    top += side.height + 140;
  }

  await File(a['dst']! as String).writeAsBytes(img.encodeJpg(canvas, quality: 92), flush: true);
}
