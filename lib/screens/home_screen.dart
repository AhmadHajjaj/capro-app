import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../core/layout.dart';
import '../core/theme.dart';
import '../models/scan_doc.dart';
import '../services/pdf_service.dart';
import '../services/scanner.dart';
import '../state/library.dart';
import '../widgets/busy.dart';
import '../widgets/doc_card.dart';
import '../widgets/logo.dart';
import 'editor_screen.dart';
import 'scan_flow.dart';

// المستندات
class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  String _query = '';

  @override
  Widget build(BuildContext context) {
    final library = context.watch<Library>();
    final q = _query.trim();
    final docs = q.isEmpty
        ? library.docs
        : library.docs.where((d) => d.title.contains(q) || (d.text?.contains(q) ?? false)).toList();

    return SafeArea(
      bottom: false,
      child: CustomScrollView(
        slivers: [
          SliverPadding(
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 0),
            sliver: SliverToBoxAdapter(
              child: Row(
                children: [
                  if (!context.isWide) ...[const CaproMark(size: 40), const SizedBox(width: 12)],
                  const Expanded(child: Align(alignment: AlignmentDirectional.centerStart, child: CaproWordmark())),
                ],
              ),
            ),
          ),
          SliverPadding(
            padding: const EdgeInsets.fromLTRB(20, 18, 20, 0),
            sliver: SliverToBoxAdapter(
              child: SearchBar(
                hintText: 'ابحث في العناوين والنصوص',
                leading: const Icon(Icons.search, color: Brand.muted),
                elevation: const WidgetStatePropertyAll(0),
                backgroundColor: const WidgetStatePropertyAll(Brand.surface),
                side: const WidgetStatePropertyAll(BorderSide(color: Brand.line)),
                padding: const WidgetStatePropertyAll(EdgeInsets.symmetric(horizontal: 14)),
                onChanged: (v) => setState(() => _query = v),
              ),
            ),
          ),
          const SliverPadding(
            padding: EdgeInsets.fromLTRB(20, 18, 20, 4),
            sliver: SliverToBoxAdapter(child: _QuickModes()),
          ),
          if (docs.isEmpty)
            SliverFillRemaining(hasScrollBody: false, child: _Empty(searching: q.isNotEmpty))
          else
            SliverPadding(
              padding: const EdgeInsets.fromLTRB(20, 16, 20, 110),
              sliver: SliverGrid.builder(
                itemCount: docs.length,
                gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: context.gridColumns,
                  mainAxisSpacing: 14,
                  crossAxisSpacing: 14,
                  childAspectRatio: 0.72,
                ),
                itemBuilder: (context, i) {
                  final doc = docs[i];
                  return DocCard(
                    doc: doc,
                    onTap: () => Navigator.of(context).push(
                      MaterialPageRoute(builder: (_) => EditorScreen(docId: doc.id)),
                    ),
                    onMore: () => showDocMenu(context, doc),
                  );
                },
              ),
            ),
        ],
      ),
    );
  }
}

class _QuickModes extends StatelessWidget {
  const _QuickModes();

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      height: 44,
      child: ListView(
        scrollDirection: Axis.horizontal,
        children: [
          for (final mode in ScanMode.values)
            Padding(
              padding: const EdgeInsetsDirectional.only(end: 8),
              child: ActionChip(
                avatar: Icon(modeIcon(mode), size: 18, color: Brand.gold),
                label: Text(mode.label),
                backgroundColor: Brand.surface,
                side: const BorderSide(color: Brand.line),
                shape: const StadiumBorder(),
                onPressed: () => startScan(context, mode),
              ),
            ),
        ],
      ),
    );
  }
}

class _Empty extends StatelessWidget {
  const _Empty({required this.searching});

  final bool searching;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.all(32),
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          const CaproMark(size: 72),
          const SizedBox(height: 18),
          Text(
            searching ? 'ما لقينا شي' : 'ابدأ بأول مستند',
            style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 6),
          Text(
            searching ? 'جرّب كلمة ثانية' : 'اضغط «مسح» وصوّر أي ورقة، والباقي علينا',
            textAlign: TextAlign.center,
            style: const TextStyle(color: Brand.muted),
          ),
        ],
      ),
    );
  }
}

// خيارات المستند
Future<void> showDocMenu(BuildContext context, ScanDoc doc) {
  final library = context.read<Library>();

  return showModalBottomSheet<void>(
    context: context,
    builder: (sheet) => SafeArea(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          ListTile(
            leading: const Icon(Icons.ios_share),
            title: const Text('مشاركة PDF'),
            onTap: () async {
              Navigator.pop(sheet);
              final file = await busy(context, 'نجهّز الملف…', () => PdfService.export(doc));
              if (file != null && context.mounted) await PdfService.share(context, [file]);
            },
          ),
          ListTile(
            leading: const Icon(Icons.drive_file_rename_outline),
            title: const Text('إعادة تسمية'),
            onTap: () async {
              Navigator.pop(sheet);
              final name = await askText(context, 'اسم المستند', doc.title);
              if (name != null) await library.rename(doc, name);
            },
          ),
          ListTile(
            leading: const Icon(Icons.delete_outline, color: Brand.danger),
            title: const Text('حذف', style: TextStyle(color: Brand.danger)),
            onTap: () async {
              Navigator.pop(sheet);
              final ok = await confirm(context, 'حذف «${doc.title}»؟', 'ما تقدر ترجعه بعد الحذف.');
              if (ok) await library.delete(doc);
            },
          ),
        ],
      ),
    ),
  );
}

Future<String?> askText(BuildContext context, String title, String initial) {
  return showDialog<String>(
    context: context,
    builder: (_) => _TextDialog(title: title, initial: initial),
  );
}

class _TextDialog extends StatefulWidget {
  const _TextDialog({required this.title, required this.initial});

  final String title;
  final String initial;

  @override
  State<_TextDialog> createState() => _TextDialogState();
}

class _TextDialogState extends State<_TextDialog> {
  late final _controller = TextEditingController(text: widget.initial);

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: Text(widget.title),
      content: TextField(
        controller: _controller,
        autofocus: true,
        textInputAction: TextInputAction.done,
        onSubmitted: (v) => Navigator.pop(context, v),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('إلغاء')),
        FilledButton(onPressed: () => Navigator.pop(context, _controller.text), child: const Text('حفظ')),
      ],
    );
  }
}

Future<bool> confirm(BuildContext context, String title, String body) async {
  final ok = await showDialog<bool>(
    context: context,
    builder: (dialog) => AlertDialog(
      title: Text(title),
      content: Text(body),
      actions: [
        TextButton(onPressed: () => Navigator.pop(dialog, false), child: const Text('إلغاء')),
        FilledButton(
          style: FilledButton.styleFrom(backgroundColor: Brand.danger, foregroundColor: Colors.white),
          onPressed: () => Navigator.pop(dialog, true),
          child: const Text('حذف'),
        ),
      ],
    ),
  );
  return ok ?? false;
}
