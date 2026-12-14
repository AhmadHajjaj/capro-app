import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../core/theme.dart';

// رمز CAPro: حرف C يحضن «ك»
class CaproMark extends StatelessWidget {
  const CaproMark({super.key, this.size = 40, this.tile = true});

  final double size;
  final bool tile;

  @override
  Widget build(BuildContext context) {
    final mark = CustomPaint(size: Size.square(size), painter: _MarkPainter());
    if (!tile) return mark;

    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        color: Brand.ink,
        borderRadius: BorderRadius.circular(size * 0.26),
        border: Border.all(color: Brand.line),
      ),
      padding: EdgeInsets.all(size * 0.14),
      child: mark,
    );
  }
}

class CaproWordmark extends StatelessWidget {
  const CaproWordmark({super.key, this.size = 22});

  final double size;

  @override
  Widget build(BuildContext context) {
    return Text.rich(
      TextSpan(children: [
        const TextSpan(text: 'CA'),
        TextSpan(text: 'Pro', style: TextStyle(color: Brand.gold, fontWeight: FontWeight.w500, fontSize: size)),
      ]),
      textDirection: TextDirection.ltr,
      style: TextStyle(fontSize: size, fontWeight: FontWeight.w700, letterSpacing: -0.5, color: Brand.text),
    );
  }
}

class _MarkPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final u = size.width / 48;

    // القوس: مركزه (25.2, 24) ونصف قطره 14
    final arc = Paint()
      ..color = Brand.text
      ..style = PaintingStyle.stroke
      ..strokeWidth = 4.5 * u
      ..strokeCap = StrokeCap.round;
    final start = math.atan2(-10, 9.8);
    final sweep = -(2 * math.pi - 2 * start.abs());
    canvas.drawArc(
      Rect.fromCircle(center: Offset(25.2 * u, 24 * u), radius: 14 * u),
      start,
      sweep,
      false,
      arc,
    );

    final kaf = TextPainter(
      text: TextSpan(
        text: 'ك',
        style: TextStyle(fontFamily: 'Plex', fontSize: 19 * u, fontWeight: FontWeight.w700, color: Brand.gold, height: 1),
      ),
      textDirection: TextDirection.rtl,
    )..layout();
    kaf.paint(canvas, Offset(25 * u - kaf.width / 2, 25 * u - kaf.height / 2));
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}
