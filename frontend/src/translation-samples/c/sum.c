#include <stdio.h>
int main(void) {
    int n, total = 0;
    while (scanf("%d", &n) == 1) total += n;
    printf("%d\n", total);
    return 0;
}
