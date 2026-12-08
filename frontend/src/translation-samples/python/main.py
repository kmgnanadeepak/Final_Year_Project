from scores import passing_scores

if __name__ == "__main__":
    try:
        scores = [int(value) for value in input("Scores: ").split()]
        print(passing_scores(scores))
    except ValueError:
        print("Enter whole numbers.")
