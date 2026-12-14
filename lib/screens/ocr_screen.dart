import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';
import 'package:share_plus/share_plus.dart';

import '../core/theme.dart';
import '../models/scan_doc.dart';
import '../state/library.dart';
import '../widgets/busy.dart';

// نتيجة قراءة النص، قابلة للتعديل
class OcrScreen extends StatefulWidget {
  const OcrScreen({super.key, required this.doc});

  final ScanDoc doc;

  @override
  State<OcrScreen> createState() => _OcrScreenState();
}

class _OcrScreenState extends State<OcrScreen> {
  late final _text = TextEditingController(text: widget.doc.text ?? '');
  late final Library _library;
  late final bool _nothing;

  @override
  void initState() {
    super.initState();
    _library = context.read<Library>();
    _nothing = (widget.doc.text ?? '').trim().isEmpty;
  }

  @override
  void dispose() {
    // نحفظ أي تعديل عند الخروج
    if (_text.text != (widget.doc.text ?? '')) _library.setText(widget.doc, _text.text);
    _text.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final empty = _text.text.trim().isEmpty;

    return Scaffold(
      appBar: AppBar(
        title: const Text('النص المستخرج'),
        actions: [
          IconButton(
            tooltip: 'نسخ',
            icon: const Icon(Icons.copy_rounded),
            onPressed: empty
                ? null
                : () async {
                    await Clipboard.setData(ClipboardData(text: _text.text));
                    if (context.mounted) toast(context, 'تم النسخ');
                  },
          ),
          Builder(
            builder: (anchor) => IconButton(
              tooltip: 'مشاركة',
              icon: const Icon(Icons.ios_share),
              onPressed: empty
                  ? null
                  : () {
                      final box = anchor.findRenderObject() as RenderBox?;
                      SharePlus.instance.share(ShareParams(
                        text: _text.text,
                        sharePositionOrigin: box == null ? null : box.localToGlobal(Offset.zero) & box.size,
                      ));
                    },
            ),
          ),
        ],
      ),
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 820),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: _nothing
                  ? const Center(
                      child: Text('ما لقينا نص واضح. جرّب فلتر «أبيض وأسود» وصوّر بإضاءة أقوى.',
                          textAlign: TextAlign.center, style: TextStyle(color: Brand.muted)),
                    )
                  : TextField(
                      controller: _text,
                      maxLines: null,
                      expands: true,
                      textAlignVertical: TextAlignVertical.top,
                      style: const TextStyle(fontSize: 16, height: 1.7),
                      onChanged: (_) => setState(() {}),
                      decoration: InputDecoration(
                        filled: true,
                        fillColor: Brand.surface,
                        border: OutlineInputBorder(
                          borderRadius: BorderRadius.circular(18),
                          borderSide: const BorderSide(color: Brand.line),
                        ),
                        enabledBorder: OutlineInputBorder(
                          borderRadius: BorderRadius.circular(18),
                          borderSide: const BorderSide(color: Brand.line),
                        ),
                      ),
                    ),
            ),
          ),
        ),
      ),
    );
  }
}
