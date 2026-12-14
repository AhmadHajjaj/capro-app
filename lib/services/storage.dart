import 'dart:convert';
import 'dart:io';

import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:uuid/uuid.dart';

import '../models/scan_doc.dart';

// التخزين على الجهاز فقط
// المسارات تُحفظ نسبية لأن مجلد التطبيق في iOS يتغير مع التحديث
class Storage {
  Storage._(this.root);

  static late final Storage i;
  static const _uuid = Uuid();

  final Directory root;

  static Future<void> init() async {
    final docs = await getApplicationDocumentsDirectory();
    final root = Directory(p.join(docs.path, 'capro'));
    await root.create(recursive: true);
    i = Storage._(root);
  }

  File _index() => File(p.join(root.path, 'index.json'));
  File _settings() => File(p.join(root.path, 'settings.json'));

  String newId() => _uuid.v4();

  File file(String rel) => File(p.join(root.path, rel));

  Directory docDir(String docId) => Directory(p.join(root.path, 'docs', docId));

  // مسار جديد لصفحة
  Future<String> newPath(String docId, {String ext = 'jpg'}) async {
    final dir = docDir(docId);
    await dir.create(recursive: true);
    return p.join('docs', docId, '${_uuid.v4()}.$ext');
  }

  Future<String> importFile(String docId, String source) async {
    final ext = p.extension(source).replaceFirst('.', '').toLowerCase();
    final rel = await newPath(docId, ext: ext.isEmpty ? 'jpg' : ext);
    await File(source).copy(file(rel).path);
    return rel;
  }

  Future<String> writeBytes(String docId, List<int> bytes, {String ext = 'jpg'}) async {
    final rel = await newPath(docId, ext: ext);
    await file(rel).writeAsBytes(bytes, flush: true);
    return rel;
  }

  Future<Directory> temp() async {
    final dir = Directory(p.join((await getTemporaryDirectory()).path, 'capro'));
    await dir.create(recursive: true);
    return dir;
  }

  Future<List<ScanDoc>> loadDocs() async {
    final f = _index();
    if (!await f.exists()) return [];
    try {
      final list = jsonDecode(await f.readAsString()) as List;
      return list.map((e) => ScanDoc.fromJson(Map<String, dynamic>.from(e as Map))).toList();
    } on FormatException {
      return [];
    }
  }

  Future<void> saveDocs(List<ScanDoc> docs) =>
      _writeJson(_index(), docs.map((d) => d.toJson()).toList());

  Future<void> deleteDoc(String id) async {
    final dir = docDir(id);
    if (await dir.exists()) await dir.delete(recursive: true);
  }

  Future<Map<String, dynamic>> loadSettings() async {
    final f = _settings();
    if (!await f.exists()) return {};
    try {
      return Map<String, dynamic>.from(jsonDecode(await f.readAsString()) as Map);
    } on FormatException {
      return {};
    }
  }

  Future<void> saveSettings(Map<String, dynamic> data) => _writeJson(_settings(), data);

  // كتابة آمنة: ملف مؤقت ثم إعادة تسمية
  Future<void> _writeJson(File target, Object data) async {
    final tmp = File('${target.path}.tmp');
    await tmp.writeAsString(jsonEncode(data), flush: true);
    await tmp.rename(target.path);
  }
}
