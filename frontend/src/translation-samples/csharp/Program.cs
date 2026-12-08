using System;
using System.Collections.Generic;
class Program {
    static void Main() {
        var counts = new Dictionary<string, int>();
        foreach (string word in new[] {"apple", "pear", "apple"})
            counts[word] = counts.GetValueOrDefault(word) + 1;
        Console.WriteLine(counts["apple"]);
    }
}
