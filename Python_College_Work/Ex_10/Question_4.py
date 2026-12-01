expenses = [
    ("Food", 450),
    ("Transport", 300),
    ("Accommodation", 1500),
    ("Shopping", 800),
    ("Food", 250),
    ("Transport", 200),
    ("Food", 350)
]

print("All Expense Records:")
total = 0
for category, amount in expenses:
    print(category, amount)
    total += amount
print("Total Expenditure: ", total)

category_totals = {}
for category, amount in expenses:
    category_totals[category] = category_totals.get(category, 0) + amount

print("Category-wise Expenditure:")
for category in category_totals:
    print(category, category_totals[category])

highest_category = max(category_totals, key=category_totals.get)
print("Highest expenditure category: ", highest_category)


search_category = input("Enter an expense category: ")
if search_category in category_totals:
    print("Total spent on", search_category, ": ", category_totals[search_category])
else:
    print("No expenses recorded under", search_category)


with open("travel_expenses.txt", "w") as file:
    file.write("Expense Records\n")
    for category, amount in expenses:
        file.write(f"{category}: {amount}\n")
    file.write("Category-wise Summary\n")
    for category in category_totals:
        file.write(f"{category}: {category_totals[category]}\n")
    file.write(f"\nTotal Expenditure: {total}\n")

# Read and display the file
print("\nContents of travel_expenses.txt:")
with open("travel_expenses.txt", "r") as file:
    print(file.read())