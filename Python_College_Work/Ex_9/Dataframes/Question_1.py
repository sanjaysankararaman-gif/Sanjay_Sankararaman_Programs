import pandas as pd

data = { 'Consumer_ID': [101, 102, 103, 104, 105, 106, 106, 107], 'Consumer_Name': ['Arun', 'Priya', 'Kumar', 'Divya', 'Rahul', 'Meena', 'Meena', 'Suresh'], 'Area': ['Adyar', 'Velachery', 'Tambaram', 'Adyar', 'Velachery', 'Tambaram', 'Tambaram', 'Adyar'], 'Units_Consumed': [250, None, 180, 320, None, 210, 210, 280], 'Bill_Amount': [1250, 900, None, 1600, 1100, None, None, 1400], 'Billing_Month': ['January', 'January', 'January', 'January', 'February', 'February', 'February', 'February'] }

df = pd.DataFrame(data)


print(df)

print()

#(b)
print("(b)")

print("Columns")
print(df.columns)

print()

#(c)
print("(c)")
print("Dimensions: ", df.ndim)
rows, cols = df.shape
print("Rows: ", rows)
print("Columns: ", cols)

print()


#(d)
print("(d)")
print("First 5 records")
print()

print(df.head(5))

print("Last 3 records")
print(df.tail(3))


print()

#(e)
print("(e)")
print(df.describe())

print()

#(f)
print("(f)")
print(df[['Consumer_Name','Area', 'Units_Consumed']])

print()

#(g)
print("(g)")
print(df[(df['Units_Consumed'] > 200)])

#(e)
print("(e)")
