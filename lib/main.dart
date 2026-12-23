import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'package:url_launcher/url_launcher.dart';

const source = 'https://ilboudoregis1-maker.github.io/cns-store/apps.json';
const accent = Color(0xFF2438C9);

void main() => runApp(MaterialApp(
    title: 'CNS Store',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(colorSchemeSeed: accent),
    darkTheme: ThemeData(colorSchemeSeed: accent, brightness: Brightness.dark),
    home: const Boutique()));

class Boutique extends StatefulWidget {
  const Boutique({super.key});
  @override
  State<Boutique> createState() => _S();
}

class _S extends State<Boutique> {
  late Future<List> apps = charger();
  String q = '';

  Future<List> charger() async {
    final r = await http.get(Uri.parse(source)).timeout(const Duration(seconds: 20));
    if (r.statusCode != 200) throw Exception('${r.statusCode}');
    return jsonDecode(utf8.decode(r.bodyBytes)) as List;
  }

  Future<void> actualiser() async {
    setState(() {
      apps = charger();
    });
    await apps.catchError((_) => []);
  }

  @override
  Widget build(BuildContext context) => Scaffold(
      appBar: AppBar(title: const Text('CNS Corp'), actions: [
        IconButton(onPressed: actualiser, icon: const Icon(Icons.refresh))
      ]),
      body: Column(children: [
        Padding(
            padding: const EdgeInsets.all(12),
            child: TextField(
                onChanged: (v) => setState(() => q = v.toLowerCase()),
                decoration: const InputDecoration(
                    prefixIcon: Icon(Icons.search), hintText: 'Rechercher une application', border: OutlineInputBorder()))),
        Expanded(
            child: FutureBuilder<List>(
                future: apps,
                builder: (_, s) {
                  if (s.connectionState != ConnectionState.done) return const Center(child: CircularProgressIndicator());
                  if (s.hasError) return Center(child: FilledButton(onPressed: actualiser, child: const Text('Pas de connexion. Réessayer')));
                  final l = s.data!.where((a) => '${a['nom']}'.toLowerCase().contains(q)).toList();
                  return RefreshIndicator(
                      onRefresh: actualiser,
                      child: ListView(children: [
                        for (final a in l)
                          ListTile(
                              leading: CircleAvatar(child: Text('${a['nom']}'.substring(0, 1))),
                              title: Text('${a['nom']}'),
                              subtitle: Text('${a['description']}'),
                              trailing: '${a['lien']}'.startsWith('https://')
                                  ? FilledButton(
                                      onPressed: () => launchUrl(Uri.parse('${a['lien']}'), mode: LaunchMode.externalApplication),
                                      child: const Text('Télécharger'))
                                  : const Text('Bientôt'))
                      ]));
                }))
      ]));
}
