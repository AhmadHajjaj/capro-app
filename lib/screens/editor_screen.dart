import 'dart:typed_data';

import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/layout.dart';
import '../core/theme.dart';
import '../models/scan_doc.dart';
import '../models/scan_page.dart';
import '../services/ocr.dart';
import '../services/pdf_service.dart';
import '../services/scanner.dart';
import '../services/storage.dart';
import '../state/library.dart';
import '../state/settings.dart';
import '../widgets/busy.dart';
import 'home_screen.dart';
import 'ocr_screen.dart';
import 'sign_screen.dart';

// تعديل المستند
class EditorScreen extends StatefulWidget {
  const EditorScreen({super.key, required this.docId});

  final String docId;

  @override
  State<EditorScreen> createState() => _EditorScreenState();
}

class _EditorScreenState extends State<EditorScreen> {
  final _pager = PageController();
  int _index = 0;

  @override
  void dispose() {
    _pager.dispose();
    super.dispose();
  }

  Library get _library => context.read<Library>();

  @override
  Widget build(BuildContext context) {
    final doc = context.watch<Library>().byId(widget.docId);
    if (doc == null || doc.pages.isEmpty) {
      return const Scaffold(body: Center(child: Text('المستند غير موجود')));
    }
    if (_index >= doc.pages.length) _index = doc.pages.length - 1;
    final page = doc.pages[_index];

    final viewer = _Viewer(
      doc: doc,
      controller: _pager,
      onPage: (i) => setState(() => _index = i),
    );

    final tools = _Tools(
      page: page,
      wide: context.isWide,
      onFilter: (f) => _edit(doc, (p) => p.filter = f),
      onRotate: () => _edit(doc, (p) => p.turns = (p.turns + 1) % 4),
      onSign: () => _sign(doc),
      onSeal: () => _seal(doc),
      onClearMarks: page.stamps.isEmpty ? null : () => _edit(doc, (p) => p.stamps.clear()),
      onOcr: () => _ocr(doc),
      onAdd: () => _addPages(doc),
      onPages: () => _pagesSheet(doc),
      onDelete: () => _deletePage(doc),
    );

    return Scaffold(
      appBar: AppBar(
        title: GestureDetector(
          onTap: () => _rename(doc),
          child: Text(doc.title, overflow: TextOverflow.ellipsis),
        ),
        actions: [
          Builder(
            builder: (anchor) => IconButton(
              tooltip: 'مشاركة PDF',
              icon: const Icon(Icons.ios_share),
              onPressed: () => _share(anchor, doc),
            ),
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: SafeArea(
        child: context.isWide
            ? Row(
                children: [
                  Expanded(child: viewer),
                  Container(
                    width: 340,
                    decoration: const BoxDecoration(
                      color: Brand.surface,
                      border: BorderDirectional(start: BorderSide(color: Brand.line)),
                    ),
                    child: tools,
                  ),
                ],
              )
            : Column(children: [Expanded(child: viewer), tools]),
      ),
    );
  }

  // كل تعديل يُطبّق على نسخة ثم يُحفظ
  Future<void> _edit(ScanDoc doc, void Function(ScanPage p) change) async {
    final page = doc.pages[_index].copy();
    change(page);
    await busy(context, 'نطبّق التعديل…', () => _library.updatePage(doc, _index, page));
  }

  Future<StampSpot?> _pickSpot() {
    return showModalBottomSheet<StampSpot>(
      context: context,
      builder: (sheet) => SafeArea(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Padding(
              padding: EdgeInsets.only(bottom: 8),
              child: Text('مكانه في الصفحة', style: TextStyle(fontWeight: FontWeight.w700, fontSize: 16)),
            ),
            for (final spot in StampSpot.values)
              ListTile(
                leading: const Icon(Icons.place_outlined),
                title: Text(spot.label),
                onTap: () => Navigator.pop(sheet, spot),
              ),
          ],
        ),
      ),
    );
  }

  // التوقيع
  Future<void> _sign(ScanDoc doc) async {
    final png = await Navigator.of(context).push<Uint8List>(
      MaterialPageRoute(fullscreenDialog: true, builder: (_) => const SignScreen()),
    );
    if (png == null || !mounted) return;
    final spot = await _pickSpot();
    if (spot == null || !mounted) return;

    final rel = await Storage.i.writeBytes(doc.id, png, ext: 'png');
    if (!mounted) return;
    await _edit(doc, (p) => p.stamps.add(Stamp(path: rel, spot: spot)));
  }

  // الختم: صورة ختم من الجهاز
  Future<void> _seal(ScanDoc doc) async {
    final files = await FilePicker.pickFiles(type: FileType.image);
    final path = files.isEmpty ? null : files.first.path;
    if (path == null || !mounted) return;
    final spot = await _pickSpot();
    if (spot == null || !mounted) return;

    final rel = await Storage.i.importFile(doc.id, path);
    if (!mounted) return;
    await _edit(doc, (p) => p.stamps.add(Stamp(path: rel, spot: spot, scale: 0.22)));
  }

  // قراءة النص من كل الصفحات
  Future<void> _ocr(ScanDoc doc) async {
    final text = await busy(context, 'نقرأ النص…', () async {
      final parts = <String>[];
      for (final p in doc.pages) {
        parts.add(await Ocr.read(Storage.i.file(p.output).path));
      }
      return parts.where((t) => t.isNotEmpty).join('\n\n— — —\n\n');
    });
    if (text == null || !mounted) return;

    await _library.setText(doc, text);
    if (!mounted) return;
    Navigator.of(context).push(MaterialPageRoute(builder: (_) => OcrScreen(doc: doc)));
  }

  Future<void> _addPages(ScanDoc doc) async {
    final fromFiles = await showModalBottomSheet<bool>(
      context: context,
      builder: (sheet) => SafeArea(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            ListTile(
              leading: const Icon(Icons.document_scanner_outlined),
              title: const Text('من الكاميرا'),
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
    if (fromFiles == null || !mounted) return;

    final filter = context.read<Settings>().filter;
    final sources = fromFiles ? await Scanner.pick() : await Scanner.camera(ScanMode.document);
    if (sources.isEmpty || !mounted) return;

    await busy(context, 'نضيف الصفحات…', () => _library.addPages(doc, sources, filter));
  }

  // ترتيب الصفحات
  Future<void> _pagesSheet(ScanDoc doc) {
    return showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      builder: (_) => DraggableScrollableSheet(
        expand: false,
        initialChildSize: 0.6,
        builder: (context, scroll) => Consumer<Library>(
          builder: (context, library, _) => ReorderableListView.builder(
            scrollController: scroll,
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
            itemCount: doc.pages.length,
            onReorder: (from, to) => library.reorder(doc, from, to),
            itemBuilder: (context, i) => ListTile(
              key: ValueKey(doc.pages[i].output),
              contentPadding: const EdgeInsets.symmetric(vertical: 4),
              leading: ClipRRect(
                borderRadius: BorderRadius.circular(6),
                child: Image.file(Storage.i.file(doc.pages[i].output), width: 44, height: 58, fit: BoxFit.cover, cacheWidth: 120),
              ),
              title: Text('صفحة ${i + 1}'),
              trailing: const Icon(Icons.drag_handle),
            ),
          ),
        ),
      ),
    );
  }

  Future<void> _deletePage(ScanDoc doc) async {
    final last = doc.pages.length == 1;
    final ok = await confirm(
      context,
      last ? 'حذف المستند؟' : 'حذف الصفحة ${_index + 1}؟',
      last ? 'هذي آخر صفحة، بينحذف المستند كامل.' : 'ما تقدر ترجعها بعد الحذف.',
    );
    if (!ok || !mounted) return;

    final library = _library;
    if (last) {
      Navigator.of(context).pop();
      await library.delete(doc);
    } else {
      await library.removePage(doc, _index);
    }
  }

  Future<void> _rename(ScanDoc doc) async {
    final name = await askText(context, 'اسم المستند', doc.title);
    if (name != null) await _library.rename(doc, name);
  }

  Future<void> _share(BuildContext anchor, ScanDoc doc) async {
    final file = await busy(context, 'نجهّز الملف…', () => PdfService.export(doc));
    if (file != null && anchor.mounted) await PdfService.share(anchor, [file]);
  }
}

class _Viewer extends StatelessWidget {
  const _Viewer({required this.doc, required this.controller, required this.onPage});

  final ScanDoc doc;
  final PageController controller;
  final ValueChanged<int> onPage;

  @override
  Widget build(BuildContext context) {
    return Stack(
      children: [
        PageView.builder(
          controller: controller,
          itemCount: doc.pages.length,
          onPageChanged: onPage,
          itemBuilder: (context, i) {
            final page = doc.pages[i];
            return InteractiveViewer(
              maxScale: 5,
              child: Center(
                child: Padding(
                  padding: const EdgeInsets.all(20),
                  child: DecoratedBox(
                    decoration: BoxDecoration(
                      boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.4), blurRadius: 24, offset: const Offset(0, 8))],
                    ),
                    child: Image.file(
                      Storage.i.file(page.output),
                      key: ValueKey(page.output),
                      fit: BoxFit.contain,
                      gaplessPlayback: true,
                    ),
                  ),
                ),
              ),
            );
          },
        ),
        if (doc.pages.length > 1)
          PositionedDirectional(
            bottom: 10,
            start: 0,
            end: 0,
            child: Center(
              child: ListenableBuilder(
                listenable: controller,
                builder: (context, _) {
                  final i = controller.hasClients ? (controller.page ?? 0).round() : 0;
                  return Container(
                    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
                    decoration: BoxDecoration(color: Brand.ink.withValues(alpha: 0.8), borderRadius: BorderRadius.circular(999)),
                    child: Text('${i + 1} / ${doc.pages.length}', style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                  );
                },
              ),
            ),
          ),
      ],
    );
  }
}

class _Tools extends StatelessWidget {
  const _Tools({
    required this.page,
    required this.wide,
    required this.onFilter,
    required this.onRotate,
    required this.onSign,
    required this.onSeal,
    required this.onClearMarks,
    required this.onOcr,
    required this.onAdd,
    required this.onPages,
    required this.onDelete,
  });

  final ScanPage page;
  final bool wide;
  final ValueChanged<PageFilter> onFilter;
  final VoidCallback onRotate;
  final VoidCallback onSign;
  final VoidCallback onSeal;
  final VoidCallback? onClearMarks;
  final VoidCallback onOcr;
  final VoidCallback onAdd;
  final VoidCallback onPages;
  final VoidCallback onDelete;

  @override
  Widget build(BuildContext context) {
    final actions = [
      (Icons.rotate_90_degrees_ccw_outlined, 'تدوير', onRotate),
      (Icons.draw_outlined, 'توقيع', onSign),
      (Icons.verified_outlined, 'ختم', onSeal),
      (Icons.text_snippet_outlined, 'قراءة النص', onOcr),
      (Icons.add_photo_alternate_outlined, 'إضافة صفحة', onAdd),
      (Icons.view_agenda_outlined, 'الصفحات', onPages),
      if (onClearMarks != null) (Icons.layers_clear_outlined, 'إزالة التوقيع', onClearMarks!),
      (Icons.delete_outline, 'حذف', onDelete),
    ];

    final filters = Wrap(
      spacing: 8,
      runSpacing: 8,
      children: [
        for (final f in PageFilter.values)
          ChoiceChip(
            label: Text(f.label),
            selected: page.filter == f,
            onSelected: (_) => onFilter(f),
            showCheckmark: false,
            selectedColor: Brand.gold,
            labelStyle: TextStyle(
              color: page.filter == f ? Brand.ink : Brand.text,
              fontWeight: FontWeight.w600,
            ),
            backgroundColor: Brand.raised,
            side: const BorderSide(color: Brand.line),
            shape: const StadiumBorder(),
          ),
      ],
    );

    // الآيباد: لوحة جانبية
    if (wide) {
      return ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const Text('الفلاتر', style: TextStyle(color: Brand.muted, fontWeight: FontWeight.w600)),
          const SizedBox(height: 12),
          filters,
          const SizedBox(height: 28),
          const Text('الأدوات', style: TextStyle(color: Brand.muted, fontWeight: FontWeight.w600)),
          const SizedBox(height: 8),
          for (final a in actions)
            ListTile(
              contentPadding: EdgeInsets.zero,
              leading: Icon(a.$1, color: a.$2 == 'حذف' ? Brand.danger : Brand.gold),
              title: Text(a.$2),
              onTap: a.$3,
            ),
        ],
      );
    }

    // الجوال: شريط سفلي
    return Container(
      decoration: const BoxDecoration(
        color: Brand.surface,
        border: Border(top: BorderSide(color: Brand.line)),
      ),
      padding: const EdgeInsets.only(top: 12, bottom: 6),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          SizedBox(
            height: 40,
            child: ListView(
              scrollDirection: Axis.horizontal,
              padding: const EdgeInsets.symmetric(horizontal: 16),
              children: [
                for (final f in PageFilter.values)
                  Padding(
                    padding: const EdgeInsetsDirectional.only(end: 8),
                    child: ChoiceChip(
                      label: Text(f.label),
                      selected: page.filter == f,
                      onSelected: (_) => onFilter(f),
                      showCheckmark: false,
                      selectedColor: Brand.gold,
                      labelStyle: TextStyle(color: page.filter == f ? Brand.ink : Brand.text, fontWeight: FontWeight.w600),
                      backgroundColor: Brand.raised,
                      side: const BorderSide(color: Brand.line),
                      shape: const StadiumBorder(),
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 8),
          SizedBox(
            height: 72,
            child: ListView(
              scrollDirection: Axis.horizontal,
              padding: const EdgeInsets.symmetric(horizontal: 8),
              children: [
                for (final a in actions)
                  SizedBox(
                    width: 76,
                    child: InkWell(
                      borderRadius: BorderRadius.circular(14),
                      onTap: a.$3,
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(a.$1, color: a.$2 == 'حذف' ? Brand.danger : Brand.text),
                          const SizedBox(height: 6),
                          Text(a.$2, style: const TextStyle(fontSize: 11.5), maxLines: 1, overflow: TextOverflow.ellipsis),
                        ],
                      ),
                    ),
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
