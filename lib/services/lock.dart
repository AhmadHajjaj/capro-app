import 'package:local_auth/local_auth.dart';

// قفل البصمة والوجه
class AppLock {
  static final _auth = LocalAuthentication();

  static Future<bool> supported() async {
    try {
      return await _auth.isDeviceSupported();
    } catch (_) {
      return false;
    }
  }

  static Future<bool> unlock() async {
    try {
      return await _auth.authenticate(
        localizedReason: 'افتح CAPro للوصول إلى مستنداتك',
        persistAcrossBackgrounding: true,
      );
    } catch (_) {
      return false;
    }
  }
}
