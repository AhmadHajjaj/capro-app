// CAPro – كابرو
// الماسح الذكي للمستندات العربية
// Ahmed A A Hajjaj

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';

import 'app.dart';
import 'services/storage.dart';
import 'state/library.dart';
import 'state/settings.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setSystemUIOverlayStyle(SystemUiOverlayStyle.light);

  await Storage.init();
  final library = Library();
  final settings = Settings();
  await Future.wait([library.load(), settings.load()]);

  runApp(
    MultiProvider(
      providers: [
        ChangeNotifierProvider.value(value: library),
        ChangeNotifierProvider.value(value: settings),
      ],
      child: const CaproApp(),
    ),
  );
}
