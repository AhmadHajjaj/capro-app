import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:path/path.dart' as p;

import '../models/scan_doc.dart';
import '../models/scan_page.dart';
import '../services/imaging.dart';
import '../services/pdf_service.dart';
import '../services/scanner.dart';
import '../services/storage.dart';

// مكتبة المستندات
class Library extends ChangeNotifier {
  final List<ScanDoc> _docs = [];
  bool ready = false;

  List<ScanDoc> get docs => List.unmodifiable(_docs);

  Future<void> load() async {
    _docs
      ..clear()
      ..addAll(await Storage.i.loadDocs())
      ..sort((a, b) => b.createdAt.compareTo(a.createdAt));
    ready = true;
    notifyListeners();
  }

  ScanDoc? byId(String id) {
    for (final d in _docs) {
      if (d.id == id) return d;
    }
    return null;
  }

  Future<void> _commit() async {
    await Storage.i.saveDocs(_docs);
    notifyListeners();
  }

  // مستند جديد من صور الكاميرا أو الملفات
  Future<ScanDoc> create(
    List<String> sources, {
    ScanMode mode = ScanMode.document,
    PageFilter filter = PageFilter.enhanced,
    String? title,
  }) async {
    final id = Storage.i.newId();
    final images = await expand(id, sources);

    final List<String> originals;
    if (mode == ScanMode.idCard || mode == ScanMode.passport) {
      final abs = images.map((r) => Storage.i.file(r).path).toList();
      originals = [await Imaging.composeA4(id, abs)];
    } else {
      originals = images;
    }

    final pages = <ScanPage>[];
    for (final rel in originals) {
      final page = ScanPage(original: rel, output: rel, filter: filter);
      await Imaging.render(id, page);
      pages.add(page);
    }

    final doc = ScanDoc(
      id: id,
      title: title ?? defaultTitle(mode),
      createdAt: DateTime.now(),
      pages: pages,
      kind: switch (mode) {
        ScanMode.idCard => DocKind.idCard,
        ScanMode.passport => DocKind.passport,
        _ => DocKind.document,
      },
    );

    _docs.insert(0, doc);
    await _commit();
    return doc;
  }

  Future<void> addPages(ScanDoc doc, List<String> sources, PageFilter filter) async {
    for (final rel in await expand(doc.id, sources)) {
      final page = ScanPage(original: rel, output: rel, filter: filter);
      await Imaging.render(doc.id, page);
      doc.pages.add(page);
    }
    await _commit();
  }

  Future<void> updatePage(ScanDoc doc, int index, ScanPage page) async {
    await Imaging.render(doc.id, page);
    doc.pages[index] = page;
    await _commit();
  }

  Future<void> removePage(ScanDoc doc, int index) async {
    final page = doc.pages.removeAt(index);
    for (final rel in {page.original, page.output}) {
      final f = Storage.i.file(rel);
      if (await f.exists()) await f.delete();
    }
    await _commit();
  }

  Future<void> reorder(ScanDoc doc, int from, int to) async {
    final page = doc.pages.removeAt(from);
    doc.pages.insert(to > from ? to - 1 : to, page);
    await _commit();
  }

  Future<void> rename(ScanDoc doc, String title) async {
    doc.title = title.trim().isEmpty ? doc.title : title.trim();
    await _commit();
  }

  Future<void> setText(ScanDoc doc, String text) async {
    doc.text = text;
    await _commit();
  }

  Future<void> delete(ScanDoc doc) async {
    _docs.remove(doc);
    await Storage.i.deleteDoc(doc.id);
    await _commit();
  }

  // الدمج: صفحات من مستندات مختلفة في ملف واحد
  Future<ScanDoc> merge(String title, List<String> pageFiles, {DocKind kind = DocKind.merged}) async {
    final id = Storage.i.newId();
    final pages = <ScanPage>[];
    for (final abs in pageFiles) {
      final rel = await Storage.i.importFile(id, abs);
      pages.add(ScanPage(original: rel, output: rel, filter: PageFilter.original));
    }

    final doc = ScanDoc(id: id, title: title, createdAt: DateTime.now(), pages: pages, kind: kind);
    _docs.insert(0, doc);
    await _commit();
    return doc;
  }

  // ملفات PDF تتحول صفحات
  Future<List<String>> expand(String docId, List<String> sources) async {
    final out = <String>[];
    for (final src in sources) {
      if (p.extension(src).toLowerCase() == '.pdf') {
        for (final png in await PdfService.rasterize(src)) {
          out.add(await Storage.i.writeBytes(docId, png, ext: 'png'));
        }
      } else if (await File(src).exists()) {
        out.add(await Storage.i.importFile(docId, src));
      }
    }
    return out;
  }

  static String now() {
    final t = DateTime.now();
    String two(int n) => n.toString().padLeft(2, '0');
    return '${t.year}-${two(t.month)}-${two(t.day)} ${two(t.hour)}:${two(t.minute)}';
  }

  static String defaultTitle(ScanMode mode) => '${mode == ScanMode.text ? 'نص' : mode.label} ${now()}';
}
