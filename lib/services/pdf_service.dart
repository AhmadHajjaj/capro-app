import 'dart:io';
import 'dart:typed_data';

import 'package:cross_file/cross_file.dart';
import 'package:flutter/widgets.dart';
import 'package:path/path.dart' as p;
import 'package:pdf/pdf.dart';
import 'package:pdf/widgets.dart' as pw;
import 'package:printing/printing.dart';
import 'package:share_plus/share_plus.dart';

import '../models/scan_doc.dart';
import 'storage.dart';

// ملفات PDF نظيفة بدون أي شعار أو علامة مائية
class PdfService {
  static Future<Uint8List> build(ScanDoc doc) async {
    final pdf = pw.Document(title: doc.title, creator: 'CAPro');

    for (final page in doc.pages) {
      final image = pw.MemoryImage(await Storage.i.file(page.output).readAsBytes());
      pdf.addPage(
        pw.Page(
          pageFormat: PdfPageFormat.a4,
          margin: pw.EdgeInsets.zero,
          build: (_) => pw.Center(child: pw.Image(image, fit: pw.BoxFit.contain)),
        ),
      );
    }
    return pdf.save();
  }

  static Future<File> export(ScanDoc doc) async {
    final dir = await Storage.i.temp();
    final file = File(p.join(dir.path, '${_safeName(doc.title)}.pdf'));
    return file.writeAsBytes(await build(doc), flush: true);
  }

  // PDF خارجي إلى صور حتى نقدر ندمجه
  static Future<List<Uint8List>> rasterize(String path) async {
    final bytes = await File(path).readAsBytes();
    final pages = <Uint8List>[];
    await for (final page in Printing.raster(bytes, dpi: 160)) {
      pages.add(await page.toPng());
    }
    return pages;
  }

  static Future<void> share(BuildContext context, List<File> files, {String? text}) async {
    final box = context.findRenderObject() as RenderBox?;
    // الآيباد يحتاج نقطة ارتكاز للنافذة
    final origin = box == null ? null : box.localToGlobal(Offset.zero) & box.size;

    await SharePlus.instance.share(
      ShareParams(
        files: files.map((f) => XFile(f.path)).toList(),
        text: text,
        sharePositionOrigin: origin,
      ),
    );
  }

  static String _safeName(String title) {
    final name = title.replaceAll(RegExp(r'[\\/:*?"<>|]'), '-').trim();
    return name.isEmpty ? 'CAPro' : name;
  }
}
