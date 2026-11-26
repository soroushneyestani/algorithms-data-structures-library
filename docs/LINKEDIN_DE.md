**Algorithms Library**

Welche Datenstruktur zu einer Aufgabe passt, hängt auch von Stabilität, Eingabereihenfolge und Kollisionsverhalten ab. Diese Fragen habe ich in einer kleinen Java-21-Bibliothek untersucht.

Die Bibliothek umfasst vier Sortierverfahren, einen unbalancierten binären Suchbaum, eine Hashtabelle mit Verkettung, einen Min-Heap und deterministische Graphtraversierung. Im synthetischen Beispiel liefern BFS und Dijkstra bei Einheitsgewichten dieselbe Distanz von zwei Kanten zwischen Depot und Hafen.

Reproduzierbare Property-Tests prüfen Sortierung, Mutationen und Erreichbarkeit anhand unabhängiger Referenzen. Für vergleichbare Operationen nutzt der Benchmark Arrays.sort, TreeSet, HashMap und PriorityQueue. Aufwärmphase, Wiederholungen und vorbereitete Eingaben machen die Messungen nachvollziehbar. Die Komplexitätsanalyse hält fest, unter welchen Annahmen sich die Kosten ändern.

In einem Windows-Lauf mit Java 21 betrug der Median auf dem dünn besetzten Graphen mit 4.096 Knoten 0,549 ms für BFS und 0,855 ms für Dijkstra mit Einheitsgewichten. Beide Distanzkarten stimmten überein.

#Java #Algorithmen #Datenstrukturen #SoftwareEngineering #Benchmarking
