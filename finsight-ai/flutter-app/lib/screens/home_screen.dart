import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:fl_chart/fl_chart.dart';
import '../services/auth_service.dart';
import '../services/transaction_service.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});
  @override State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _currentIndex = 0;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _load());
  }

  Future<void> _load() async {
    final auth = context.read<AuthService>();
    final txn  = context.read<TransactionService>();
    if (auth.token != null) {
      await txn.fetchAll(auth.token!);
      await txn.fetchSummary(auth.token!);
      await txn.startSmsListener(auth.token!);
    }
  }

  @override
  Widget build(BuildContext context) {
    final auth    = context.watch<AuthService>();
    final txnSvc  = context.watch<TransactionService>();
    final summary = txnSvc.summary;

    final pages = [
      _DashboardTab(summary: summary, txns: txnSvc.transactions),
      _TransactionsTab(txns: txnSvc.transactions),
    ];

    return Scaffold(
      appBar: AppBar(
        title: const Text('FinSight AI', style: TextStyle(fontWeight: FontWeight.w800)),
        actions: [
          IconButton(
            icon: const Icon(Icons.notifications_outlined),
            onPressed: () => Navigator.pushNamed(context, '/notifications'),
          ),
          IconButton(
            icon: const Icon(Icons.bar_chart),
            onPressed: () => Navigator.pushNamed(context, '/analytics'),
          ),
          IconButton(
            icon: const Icon(Icons.logout),
            onPressed: () async {
              await auth.logout();
              if (mounted) Navigator.pushReplacementNamed(context, '/login');
            },
          ),
        ],
      ),
      body: txnSvc.loading
          ? const Center(child: CircularProgressIndicator())
          : pages[_currentIndex],
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => Navigator.pushNamed(context, '/parse'),
        icon: const Icon(Icons.sms),
        label: const Text('Parse SMS'),
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _currentIndex,
        onDestinationSelected: (i) => setState(() => _currentIndex = i),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_outlined),
              selectedIcon: Icon(Icons.home), label: 'Dashboard'),
          NavigationDestination(icon: Icon(Icons.list_outlined),
              selectedIcon: Icon(Icons.list), label: 'Transactions'),
        ],
      ),
    );
  }
}

// ── Dashboard Tab ─────────────────────────────────────────────────────────────
class _DashboardTab extends StatelessWidget {
  final Map<String, dynamic>? summary;
  final List<Map<String, dynamic>> txns;
  const _DashboardTab({required this.summary, required this.txns});

  @override
  Widget build(BuildContext context) {
    final total = summary?['totalSpend'] ?? 0.0;
    final count = summary?['transactionCount'] ?? 0;
    final cats  = Map<String, dynamic>.from(summary?['categoryBreakdown'] ?? {});

    return RefreshIndicator(
      onRefresh: () async {
        final auth = context.read<AuthService>();
        final txnSvc = context.read<TransactionService>();
        await txnSvc.fetchAll(auth.token!);
        await txnSvc.fetchSummary(auth.token!);
      },
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          // Stat cards
          Row(children: [
            _StatCard('Total Spend', 'Rs. ${total.toStringAsFixed(0)}',
                Icons.currency_rupee, Colors.blue),
            const SizedBox(width: 12),
            _StatCard('Transactions', '$count',
                Icons.receipt_long, Colors.green),
          ]),
          const SizedBox(height: 16),

          // Category pie
          if (cats.isNotEmpty) ...[
            const Text('Category Breakdown',
                style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
            const SizedBox(height: 12),
            SizedBox(
              height: 200,
              child: PieChart(PieChartData(
                sections: cats.entries.toList().asMap().entries.map((e) {
                  final colors = [Colors.blue, Colors.green, Colors.orange,
                                  Colors.purple, Colors.teal, Colors.red];
                  return PieChartSectionData(
                    color: colors[e.key % colors.length],
                    value: (e.value.value as num).toDouble(),
                    title: e.value.key,
                    radius: 80,
                    titleStyle: const TextStyle(fontSize: 10, color: Colors.white,
                        fontWeight: FontWeight.bold),
                  );
                }).toList(),
              )),
            ),
            const SizedBox(height: 16),
          ],

          // Recent transactions
          const Text('Recent Transactions',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
          const SizedBox(height: 8),
          ...txns.take(5).map((t) => _TxnTile(t)),
        ],
      ),
    );
  }
}

class _StatCard extends StatelessWidget {
  final String label, value;
  final IconData icon;
  final Color color;
  const _StatCard(this.label, this.value, this.icon, this.color);

  @override
  Widget build(BuildContext context) => Expanded(
    child: Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Icon(icon, color: color, size: 28),
          const SizedBox(height: 8),
          Text(value, style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800, color: color)),
          Text(label, style: const TextStyle(fontSize: 12, color: Colors.grey)),
        ]),
      ),
    ),
  );
}

class _TxnTile extends StatelessWidget {
  final Map<String, dynamic> t;
  const _TxnTile(this.t);

  @override
  Widget build(BuildContext context) {
    final isCredit = t['transactionType'] == 'CREDIT';
    return Card(
      margin: const EdgeInsets.only(bottom: 8),
      child: ListTile(
        leading: CircleAvatar(
          backgroundColor: isCredit ? Colors.green[50] : Colors.red[50],
          child: Icon(isCredit ? Icons.arrow_downward : Icons.arrow_upward,
              color: isCredit ? Colors.green : Colors.red, size: 20),
        ),
        title: Text(t['merchant'] ?? 'Unknown',
            style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
        subtitle: Text(t['category'] ?? 'Other',
            style: const TextStyle(fontSize: 12, color: Colors.grey)),
        trailing: Text(
          '${isCredit ? "+" : "-"}Rs.${t['amount']?.toStringAsFixed(0)}',
          style: TextStyle(fontWeight: FontWeight.w800, fontSize: 14,
              color: isCredit ? Colors.green : Colors.red),
        ),
      ),
    );
  }
}

// ── Transactions Tab ──────────────────────────────────────────────────────────
class _TransactionsTab extends StatelessWidget {
  final List<Map<String, dynamic>> txns;
  const _TransactionsTab({required this.txns});

  @override
  Widget build(BuildContext context) {
    if (txns.isEmpty) {
      return const Center(
        child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
          Icon(Icons.receipt_long, size: 64, color: Colors.grey),
          SizedBox(height: 16),
          Text('No transactions yet.\nParse a bank SMS to get started!',
              textAlign: TextAlign.center, style: TextStyle(color: Colors.grey)),
        ]),
      );
    }
    return ListView.builder(
      padding: const EdgeInsets.all(12),
      itemCount: txns.length,
      itemBuilder: (_, i) => _TxnTile(txns[i]),
    );
  }
}
