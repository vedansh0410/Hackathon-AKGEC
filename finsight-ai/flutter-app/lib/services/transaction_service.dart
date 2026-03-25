import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;
import 'package:flutter_sms_inbox/flutter_sms_inbox.dart';
import 'package:permission_handler/permission_handler.dart';

class TransactionService extends ChangeNotifier {
  // ── Change this to your PC IP address ─────────────────────────────────────
  static const String _baseUrl = 'http://192.168.1.10:8080/api';

  List<Map<String, dynamic>> _transactions = [];
  Map<String, dynamic>?      _summary;
  bool _loading    = false;
  int  _newSmsCount = 0;

  List<Map<String, dynamic>> get transactions => _transactions;
  Map<String, dynamic>?      get summary      => _summary;
  bool                        get loading      => _loading;
  int                         get newSmsCount  => _newSmsCount;

  Map<String, String> _headers(String token) => {
    'Content-Type': 'application/json',
    'Authorization': 'Bearer $token',
  };

  // ── Request SMS permission ─────────────────────────────────────────────────
  Future<bool> requestSmsPermission() async {
    final status = await Permission.sms.request();
    return status.isGranted;
  }

  // ── Read existing SMS from inbox ───────────────────────────────────────────
  Future<int> readInboxAndParse(String token) async {
    final granted = await requestSmsPermission();
    if (!granted) {
      debugPrint('SMS permission denied');
      return 0;
    }

    try {
      final SmsQuery query = SmsQuery();
      final List<SmsMessage> messages = await query.querySms(
        kinds: [SmsQueryKind.inbox],
        count: 200,   // read last 200 SMS
      );

      int parsed = 0;
      for (final msg in messages) {
        final body = msg.body ?? '';
        if (_isBankSms(body)) {
          try {
            await parseSms(body, token, sender: msg.sender);
            parsed++;
            await Future.delayed(const Duration(milliseconds: 400));
          } catch (_) {
            // Skip duplicates silently
          }
        }
      }
      _newSmsCount = parsed;
      notifyListeners();
      return parsed;
    } catch (e) {
      debugPrint('Error reading inbox: $e');
      return 0;
    }
  }

  // ── Listen for new incoming SMS ────────────────────────────────────────────
  // Note: flutter_sms_inbox reads inbox only.
  // For real-time listening, use notification when new SMS arrives.
  Future<void> startSmsListener(String token) async {
    // Auto-read inbox when app starts
    await readInboxAndParse(token);
  }

  // ── Detect bank/UPI SMS ────────────────────────────────────────────────────
  bool _isBankSms(String sms) {
    if (sms.length < 20) return false;
    final lower = sms.toLowerCase();

    final hasMoney = lower.contains('rs.') ||
        lower.contains('rs ') ||
        lower.contains('inr') ||
        lower.contains('₹') ||
        lower.contains('debited') ||
        lower.contains('credited');

    final hasBank = lower.contains('upi') ||
        lower.contains('a/c') ||
        lower.contains('account') ||
        lower.contains('gpay') ||
        lower.contains('phonepe') ||
        lower.contains('paytm') ||
        lower.contains('bhim') ||
        lower.contains('googlepay') ||
        lower.contains('neft') ||
        lower.contains('imps');

    return hasMoney && hasBank;
  }

  // ── Parse a single SMS via backend ────────────────────────────────────────
  Future<Map<String, dynamic>> parseSms(String smsText, String token,
      {String? sender}) async {
    final res = await http.post(
      Uri.parse('$_baseUrl/transactions/parse'),
      headers: _headers(token),
      body: jsonEncode({
        'smsText': smsText,
        if (sender != null) 'sender': sender,
      }),
    );
    final body = jsonDecode(res.body);
    if (res.statusCode == 200 && body['success'] == true) {
      await fetchAll(token);
      return body['data'];
    }
    throw Exception(body['message'] ?? 'Parse failed');
  }

  // ── Fetch all transactions ─────────────────────────────────────────────────
  Future<void> fetchAll(String token) async {
    _loading = true;
    notifyListeners();
    try {
      final res = await http.get(
        Uri.parse('$_baseUrl/transactions'),
        headers: _headers(token),
      );
      final body = jsonDecode(res.body);
      if (body['success'] == true) {
        _transactions = List<Map<String, dynamic>>.from(body['data']);
      }
    } finally {
      _loading = false;
      notifyListeners();
    }
  }

  // ── Fetch summary ──────────────────────────────────────────────────────────
  Future<void> fetchSummary(String token) async {
    try {
      final res = await http.get(
        Uri.parse('$_baseUrl/analytics/summary'),
        headers: _headers(token),
      );
      final body = jsonDecode(res.body);
      if (body['success'] == true) {
        _summary = body['data'];
        notifyListeners();
      }
    } catch (e) {
      debugPrint('fetchSummary error: $e');
    }
  }

  // ── Fetch notifications ────────────────────────────────────────────────────
  Future<List<dynamic>> fetchNotifications(String token) async {
    final res = await http.get(
      Uri.parse('$_baseUrl/notifications'),
      headers: _headers(token),
    );
    final body = jsonDecode(res.body);
    return body['success'] == true ? List.from(body['data']) : [];
  }

  // ── Fetch daily spend ──────────────────────────────────────────────────────
  Future<List<dynamic>> fetchDailySpend(String token) async {
    final res = await http.get(
      Uri.parse('$_baseUrl/analytics/daily'),
      headers: _headers(token),
    );
    final body = jsonDecode(res.body);
    return body['success'] == true ? List.from(body['data']) : [];
  }

  // ── Fetch category spend ───────────────────────────────────────────────────
  Future<Map<String, dynamic>> fetchCategorySpend(String token) async {
    final res = await http.get(
      Uri.parse('$_baseUrl/analytics/category'),
      headers: _headers(token),
    );
    final body = jsonDecode(res.body);
    return body['success'] == true
        ? Map<String, dynamic>.from(body['data'])
        : {};
  }
}
