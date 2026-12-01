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
print(df['Units_Consumed'].mean())

print()

#(b)
print("(b)")
print(df['Units_Consumed'].median())

print()

#(c)
print("(c)")
print("Maximum electricity consumption: ", df['Units_Consumed'].max())
print("Minimum electricity consumption: ", df['Units_Consumed'].min())

print()

#(d)
print("(d)")
print("Total electricity consumption: ", df["Units_Consumed"].sum())

print()

#(e)
print("(e)")
print("Average Bill Amount: ", df['Bill_Amount'].mean())
print("Total Bill Amount: ", df['Bill_Amount'].sum())
