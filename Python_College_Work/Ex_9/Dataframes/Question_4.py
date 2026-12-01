import pandas as pd
data = {
'Consumer_ID': [101, 102, 103, 104, 105, 106, 106, 107],
'Consumer_Name': ['Arun', 'Priya', 'Kumar', 'Divya',
'Rahul', 'Meena', 'Meena', 'Suresh'],
'Area': ['Adyar', 'Velachery', 'Tambaram', 'Adyar',
'Velachery', 'Tambaram', 'Tambaram', 'Adyar'],
'Units_Consumed': [250, None, 180, 320, None, 210, 210, 280],
'Bill_Amount': [1250, 900, None, 1600, 1100, None, None, 1400],
'Billing_Month': ['January', 'January', 'January', 'January',
'February', 'February', 'February', 'February']
}
df = pd.DataFrame(data)


#(a)
print("(a)")
print(df.isnull())

print()

#(b)
print("(b)")
print(df.isnull().sum())

print()

#(c)
print("(c)")
print(df['Units_Consumed'].fillna(df['Units_Consumed'].mean()))

print()

#(d)
print("(d)")
print(df["Bill_Amount"].ffill())

print()

#(e)
print("(e)")
print(df.drop_duplicates())