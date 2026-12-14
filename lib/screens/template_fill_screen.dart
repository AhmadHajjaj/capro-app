import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/theme.dart';
import '../models/doc_template.dart';
import '../models/scan_doc.dart';
import '../models/scan_page.dart';
import '../services/imaging.dart';
import '../services/scanner.dart';
import '../services/storage.dart';
import '../state/library.dart';
import '../state/settings.dart';
import '../widgets/busy.dart';
import 'editor_screen.dart';

// تعبئة قالب معاملة
class TemplateFillScreen extends StatefulWidget {
  const TemplateFillScreen({super.key, required this.template});

  final DocTemplate template;

  @override
  State<TemplateFillScreen> createState() => _TemplateFillScreenState();
}

class _TemplateFillScreenState extends State<TemplateFillScreen> {
  // مسودة مؤقتة تنحذف بعد الحفظ أو الخروج
  final _draft = Storage.i.newId();
  final _slots = <int, List<String>>{};

  int get _done => _slots.values.where((v) => v.isNotEmpty).length;

  @override
  void dispose() {
    Storage.i.deleteDoc(_draft);
    super.dispose();
  }

  Future<void> _fill(int index) async {
    final slot = widget.template.slots[index];
    final filter = context.read<Settings>().filter;
    final library = context.read<Library>();

    final fromFiles = await showModalBottomSheet<bool>(
      context: context,
      builder: (sheet) => SafeArea(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Padding(
              padding: const EdgeInsets.only(bottom: 8),
              child: Text(slot.label, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 16)),
            ),
            ListTile(
              leading: const Icon(Icons.document_scanner_outlined),
              title: const Text('تصوير'),
              onTap: () => Navigator.pop(sheet, false),
            ),
            ListTile(
              leading: const Icon(Icons.upload_file_outlined),
              title: const Text('من الملفات'),
              onTap: () => Navigator.pop(sheet, true),
            ),
          ],
        ),
      ),
    );
    if (fromFiles == null) return;

    final sources = fromFiles ? await Scanner.pick() : await Scanner.camera(slot.mode);
    if (sources.isEmpty || !mounted) return;

    final pages = await busy(context, 'نجهّز «${slot.label}»…', () async {
      var originals = await library.expand(_draft, sources);
      if (slot.mode == ScanMode.idCard || slot.mode == ScanMode.passport) {
        final abs = originals.map((r) => Storage.i.file(r).path).toList();
        originals = [await Imaging.composeA4(_draft, abs)];
      }

      final out = <String>[];
      for (final rel in originals) {
        final page = ScanPage(original: rel, output: rel, filter: filter);
        await Imaging.render(_draft, page);
        out.add(page.output);
      }
      return out;
    });

    if (pages != null) setState(() => _slots[index] = pages);
  }

  Future<void> _finish() async {
    final library = context.read<Library>();
    final missing = widget.template.slots.length - _done;

    if (missing > 0) {
      final go = await showDialog<bool>(
        context: context,
        builder: (dialog) => AlertDialog(
          title: Text('باقي $missing ${missing == 1 ? 'مستند' : 'مستندات'}'),
          content: const Text('تبي تحفظ الملف بالموجود؟'),
          actions: [
            TextButton(onPressed: () => Navigator.pop(dialog, false), child: const Text('رجوع')),
            FilledButton(onPressed: () => Navigator.pop(dialog, true), child: const Text('احفظ')),
          ],
        ),
      );
      if (go != true || !mounted) return;
    }

    final files = <String>[
      for (var i = 0; i < widget.template.slots.length; i++)
        for (final rel in _slots[i] ?? const <String>[]) Storage.i.file(rel).path,
    ];

    final title = '${widget.template.title} ${Library.now()}';
    final doc = await busy(context, 'نجمع الملف…', () => library.merge(title, files, kind: DocKind.template));
    if (doc == null || !mounted) return;

    Navigator.of(context).pushReplacement(MaterialPageRoute(builder: (_) => EditorScreen(docId: doc.id)));
  }

  @override
  Widget build(BuildContext context) {
    final slots = widget.template.slots;

    return Scaffold(
      appBar: AppBar(title: Text(widget.template.title)),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 720),
          child: Column(
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 4, 16, 12),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('$_done من ${slots.length}', style: const TextStyle(color: Brand.muted)),
                    const SizedBox(height: 8),
                    ClipRRect(
                      borderRadius: BorderRadius.circular(99),
                      child: LinearProgressIndicator(
                        value: slots.isEmpty ? 0 : _done / slots.length,
                        minHeight: 6,
                        backgroundColor: Brand.raised,
                      ),
                    ),
                  ],
                ),
              ),
              Expanded(
                child: ListView.separated(
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                  itemCount: slots.length,
                  separatorBuilder: (_, __) => const SizedBox(height: 8),
                  itemBuilder: (context, i) {
                    final filled = (_slots[i] ?? const []).isNotEmpty;
                    return Card(
                      child: ListTile(
                        onTap: () => _fill(i),
                        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
                        leading: filled
                            ? ClipRRect(
                                borderRadius: BorderRadius.circular(6),
                                child: Image.file(Storage.i.file(_slots[i]!.first), width: 40, height: 52, fit: BoxFit.cover, cacheWidth: 120),
                              )
                            : Container(
                                width: 40,
                                height: 52,
                                decoration: BoxDecoration(
                                  color: Brand.raised,
                                  borderRadius: BorderRadius.circular(6),
                                  border: Border.all(color: Brand.line),
                                ),
                                child: const Icon(Icons.add, color: Brand.gold),
                              ),
                        title: Text(slots[i].label, style: const TextStyle(fontWeight: FontWeight.w600)),
                        subtitle: Text(
                          filled ? 'جاهز · اضغط للاستبدال' : slots[i].mode.hint,
                          style: TextStyle(color: filled ? Brand.teal : Brand.muted, fontSize: 13),
                        ),
                        trailing: Icon(filled ? Icons.check_circle : Icons.chevron_left, color: filled ? Brand.teal : Brand.muted),
                      ),
                    );
                  },
                ),
              ),
              SafeArea(
                top: false,
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: SizedBox(
                    width: double.infinity,
                    child: FilledButton(
                      onPressed: _done == 0 ? null : _finish,
                      child: const Text('تجميع في ملف واحد'),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
