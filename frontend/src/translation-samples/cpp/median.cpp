#include <algorithm>
#include <iostream>
#include <vector>
int main() {
    std::vector<int> values{3, 8, 1, 5, 2};
    std::sort(values.begin(), values.end());
    std::cout << values[values.size()/2] << '\n';
}
