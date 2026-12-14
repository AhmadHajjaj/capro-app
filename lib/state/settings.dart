import 'package:flutter/foundation.dart';

import '../models/scan_page.dart';
import '../services/storage.dart';

// الإعدادات
class Settings extends ChangeNotifier {
  bool lock = false;
  PageFilter filter = PageFilter.enhanced;

  Future<void> load() async {
    final j = await Storage.i.loadSettings();
    lock = j['lock'] as bool? ?? false;
    filter = PageFilter.values.asNameMap()[j['filter']] ?? PageFilter.enhanced;
    notifyListeners();
  }

  Future<void> setLock(bool value) async {
    lock = value;
    await _save();
  }

  Future<void> setFilter(PageFilter value) async {
    filter = value;
    await _save();
  }

  Future<void> _save() async {
    await Storage.i.saveSettings({'lock': lock, 'filter': filter.name});
    notifyListeners();
  }
}
