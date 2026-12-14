import 'package:flutter/material.dart';
import 'package:signature/signature.dart';

import '../core/theme.dart';

// لوحة التوقيع
class SignScreen extends StatefulWidget {
  const SignScreen({super.key});

  @override
  State<SignScreen> createState() => _SignScreenState();
}

class _SignScreenState extends State<SignScreen> {
  final _pad = SignatureController(
    penStrokeWidth: 3.2,
    penColor: const Color(0xFF13254D),
    exportBackgroundColor: Colors.transparent,
  );

  @override
  void dispose() {
    _pad.dispose();
    super.dispose();
  }

  Future<void> _done() async {
    if (_pad.isEmpty) return;
    final png = await _pad.toPngBytes();
    if (!mounted) return;
    Navigator.of(context).pop(png);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('وقّع هنا'),
        actions: [
          TextButton(onPressed: _pad.clear, child: const Text('مسح')),
          const SizedBox(width: 8),
        ],
      ),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            children: [
              Expanded(
                child: ClipRRect(
                  borderRadius: BorderRadius.circular(20),
                  child: LayoutBuilder(
                    builder: (context, box) => Signature(
                      controller: _pad,
                      width: box.maxWidth,
                      height: box.maxHeight,
                      backgroundColor: Colors.white,
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),
              const Text('التوقيع يُحفظ على جهازك فقط', style: TextStyle(color: Brand.muted, fontSize: 13)),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: FilledButton(onPressed: _done, child: const Text('اعتماد التوقيع')),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
