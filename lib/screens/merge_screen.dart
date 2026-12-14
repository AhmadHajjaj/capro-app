import 'dart:io';

import 'package:flutter/material.dart';
import 'package:path/path.dart' as p;
import 'package:provider/provider.dart';

import '../core/theme.dart';
import '../models/scan_doc.dart';
import '../services/pdf_service.dart';
import '../services/scanner.dart';
import '../services/storage.dart';
import '../state/library.dart';
import '../widgets/busy.dart';
import 'editor_screen.dart';

// دمج PDF
class MergeScreen extends StatefulWidget {
  const MergeScreen({super.key});

  @override
  State<MergeScreen> createState() => _MergeScreenState();
}

class _Item {
  _Item(this.path, this.label);
  final String path;
  final String label;
}

class _MergeScreenState extends State<MergeScreen> {
  final _items = <_Item>[];
  final _title = TextEditingController(text: 'ملف مدمج');

  @override
  void dispose() {
    _title.dispose();
    super.dispose();
  }

  Future<void> _fromLibrary() async {
    final docs = context.read<Library>().docs;
    if (docs.isEmpty) {
      toast(context, 'ما عندك مستندات بعد');
      return;
    }

    final picked = await showModalBottomSheet<List<ScanDoc>>(
      context: context,
      isScrollControlled: true,
      builder: (_) => _DocPicker(docs: docs),
    );
    if (picked == null) return;

    setState(() {
      for (final doc in picked) {
        for (var i = 0; i < doc.pages.length; i++) {
          _items.add(_Item(Storage.i.file(doc.pages[i].output).path, '${doc.title} · ${i + 1}'));
        }
      }
    });
  }

  Future<void> _fromFiles() async {
    final sources = await Scanner.pick();
    if (sources.isEmpty || !mounted) return;

    final added = await busy(context, 'نقرأ الملفات…', () async {
      final tmp = await Storage.i.temp();
      final out = <_Item>[];
      for (final src in sources) {
        final name = p.basenameWithoutExtension(src);
        if (p.extension(src).toLowerCase() == '.pdf') {
          final pages = await PdfService.rasterize(src);
          for (var i = 0; i < pages.length; i++) {
            final f = File(p.join(tmp.path, '${Storage.i.newId()}.png'));
            await f.writeAsBytes(pages[i]);
            out.add(_Item(f.path, '$name · ${i + 1}'));
          }
        } else {
          out.add(_Item(src, name));
        }
      }
      return out;
    });
    if (added != null) setState(() => _items.addAll(added));
  }

  Future<void> _merge() async {
    final library = context.read<Library>();
    final title = _title.text.trim().isEmpty ? 'ملف مدمج' : _title.text.trim();

    final doc = await busy(context, 'ندمج الصفحات…', () => library.merge(title, _items.map((e) => e.path).toList()));
    if (doc == null || !mounted) return;

    setState(_items.clear);
    Navigator.of(context).push(MaterialPageRoute(builder: (_) => EditorScreen(docId: doc.id)));
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('دمج PDF')),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 760),
          child: Column(
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 4, 16, 12),
                child: Row(
                  children: [
                    Expanded(
                      child: OutlinedButton.icon(
                        onPressed: _fromLibrary,
                        icon: const Icon(Icons.folder_outlined),
                        label: const Text('من مستنداتي'),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: OutlinedButton.icon(
                        onPressed: _fromFiles,
                        icon: const Icon(Icons.upload_file_outlined),
                        label: const Text('من الملفات'),
                      ),
                    ),
                  ],
                ),
              ),
              Expanded(
                child: _items.isEmpty
                    ? const Center(
                        child: Padding(
                          padding: EdgeInsets.all(32),
                          child: Text(
                            'اختر مستندات أو ملفات PDF، رتّبها بالسحب، وادمجها في ملف واحد',
                            textAlign: TextAlign.center,
                            style: TextStyle(color: Brand.muted),
                          ),
                        ),
                      )
                    : ReorderableListView.builder(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        itemCount: _items.length,
                        onReorder: (from, to) => setState(() {
                          final item = _items.removeAt(from);
                          _items.insert(to > from ? to - 1 : to, item);
                        }),
                        itemBuilder: (context, i) {
                          final item = _items[i];
                          return Card(
                            key: ObjectKey(item),
                            margin: const EdgeInsets.only(bottom: 8),
                            child: ListTile(
                              leading: ClipRRect(
                                borderRadius: BorderRadius.circular(6),
                                child: Image.file(File(item.path), width: 40, height: 52, fit: BoxFit.cover, cacheWidth: 120),
                              ),
                              title: Text(item.label, maxLines: 1, overflow: TextOverflow.ellipsis),
                              subtitle: Text('صفحة ${i + 1}', style: const TextStyle(color: Brand.muted)),
                              trailing: IconButton(
                                tooltip: 'إزالة',
                                icon: const Icon(Icons.close),
                                onPressed: () => setState(() => _items.removeAt(i)),
                              ),
                            ),
                          );
                        },
                      ),
              ),
              if (_items.isNotEmpty)
                SafeArea(
                  top: false,
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      children: [
                        TextField(controller: _title, decoration: const InputDecoration(labelText: 'اسم الملف')),
                        const SizedBox(height: 12),
                        SizedBox(
                          width: double.infinity,
                          child: FilledButton.icon(
                            onPressed: _merge,
                            icon: const Icon(Icons.merge_type),
                            label: Text('دمج ${_items.length} صفحة'),
                          ),
                        ),
                      ],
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

class _DocPicker extends StatefulWidget {
  const _DocPicker({required this.docs});

  final List<ScanDoc> docs;

  @override
  State<_DocPicker> createState() => _DocPickerState();
}

class _DocPickerState extends State<_DocPicker> {
  final _chosen = <ScanDoc>[];

  @override
  Widget build(BuildContext context) {
    return DraggableScrollableSheet(
      expand: false,
      initialChildSize: 0.7,
      builder: (context, scroll) => Column(
        children: [
          Expanded(
            child: ListView(
              controller: scroll,
              children: [
                for (final doc in widget.docs)
                  CheckboxListTile(
                    value: _chosen.contains(doc),
                    onChanged: (on) => setState(() {
                      if (on == true) {
                        _chosen.add(doc);
                      } else {
                        _chosen.remove(doc);
                      }
                    }),
                    title: Text(doc.title, maxLines: 1, overflow: TextOverflow.ellipsis),
                    subtitle: Text('${doc.pages.length} صفحة', style: const TextStyle(color: Brand.muted)),
                  ),
              ],
            ),
          ),
          SafeArea(
            top: false,
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: SizedBox(
                width: double.infinity,
                child: FilledButton(
                  onPressed: _chosen.isEmpty ? null : () => Navigator.pop(context, List.of(_chosen)),
                  child: Text('إضافة (${_chosen.length})'),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
