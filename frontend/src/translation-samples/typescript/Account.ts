class Account {
  constructor(private balance: number) {}
  withdraw(amount: number): number {
    if (amount < 0 || amount > this.balance) throw new RangeError("Invalid amount");
    return this.balance -= amount;
  }
}
console.log(new Account(20).withdraw(7));
