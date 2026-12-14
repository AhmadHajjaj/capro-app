import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/theme.dart';
import '../services/ocr.dart';
import '../services/scanner.dart';
import '../services/storage.dart';
import '../state/library.dart';
import '../state/settings.dart';
import '../widgets/busy.dart';
import 'editor_screen.dart';
import 'ocr_screen.dart';

// المسح من البداية للنهاية
Future<void> startScan(BuildContext context, ScanMode mode, {bool fromFiles = false}) async {
  final library = context.read<Library>();
  final filter = context.read<Settings>().filter;

  final List<String> sources;
  try {
    sources = fromFiles ? await Scanner.pick() : await Scanner.camera(mode);
  } catch (_) {
    if (context.mounted) toast(context, 'ما قدرنا نفتح الكاميرا، تأكد من الصلاحية');
    return;
  }
  if (sources.isEmpty || !context.mounted) return;

  if (mode == ScanMode.idCard && sources.length < 2 && !fromFiles) {
    toast(context, 'صوّرنا وجه واحد فقط، تقدر تضيف الثاني لاحقاً');
  }

  final doc = await busy(context, 'نجهّز المستند…', () => library.create(sources, mode: mode, filter: filter));
  if (doc == null || !context.mounted) return;

  if (mode == ScanMode.text) {
    final text = await busy(context, 'نقرأ النص…', () => Ocr.read(Storage.i.file(doc.pages.first.output).path));
    if (text == null || !context.mounted) return;
    await library.setText(doc, text);
    if (!context.mounted) return;
    Navigator.of(context).push(MaterialPageRoute(builder: (_) => OcrScreen(doc: doc)));
    return;
  }

  Navigator.of(context).push(MaterialPageRoute(builder: (_) => EditorScreen(docId: doc.id)));
}

// قائمة اختيار وضع المسح
Future<void> showScanSheet(BuildContext context) {
  return showModalBottomSheet<void>(
    context: context,
    builder: (sheet) => SafeArea(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(16, 0, 16, 16),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            const Padding(
              padding: EdgeInsets.only(bottom: 12),
              child: Text('مسح جديد', style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700)),
            ),
            for (final mode in ScanMode.values)
              _ModeTile(
                icon: modeIcon(mode),
                title: mode.label,
                subtitle: mode.hint,
                onTap: () {
                  Navigator.pop(sheet);
                  startScan(context, mode);
                },
              ),
            _ModeTile(
              icon: Icons.upload_file_outlined,
              title: 'استيراد',
              subtitle: 'صور أو PDF من جهازك',
              onTap: () {
                Navigator.pop(sheet);
                startScan(context, ScanMode.document, fromFiles: true);
              },
            ),
          ],
        ),
      ),
    ),
  );
}

IconData modeIcon(ScanMode mode) => switch (mode) {
      ScanMode.document => Icons.document_scanner_outlined,
      ScanMode.idCard => Icons.badge_outlined,
      ScanMode.passport => Icons.menu_book_outlined,
      ScanMode.text => Icons.text_snippet_outlined,
    };

class _ModeTile extends StatelessWidget {
  const _ModeTile({required this.icon, required this.title, required this.subtitle, required this.onTap});

  final IconData icon;
  final String title;
  final String subtitle;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      onTap: onTap,
      contentPadding: const EdgeInsets.symmetric(horizontal: 4),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
      leading: Container(
        width: 44,
        height: 44,
        decoration: BoxDecoration(color: Brand.raised, borderRadius: BorderRadius.circular(14)),
        child: Icon(icon, color: Brand.gold),
      ),
      title: Text(title, style: const TextStyle(fontWeight: FontWeight.w600)),
      subtitle: Text(subtitle, style: const TextStyle(color: Brand.muted, fontSize: 13)),
    );
  }
}
