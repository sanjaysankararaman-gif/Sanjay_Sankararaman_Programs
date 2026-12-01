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
for area, group in df.groupby('Area'):
    print(f"\nArea: {area}")
    print(group)


print()

#(b)
print("(b)")
print(df.groupby("Area")['Units_Consumed'].mean())

print()

#(c)
print("(c)")
print(df.groupby("Billing_Month")['Units_Consumed'].sum())

print()

#(d)
print("(d)")
print(df.groupby("Area")['Consumer_ID'].count())

#(e)
print("(e)")
result = df.groupby('Area').agg(
    Avg_Units=('Units_Consumed', 'mean'),
    Max_Units=('Units_Consumed', 'max'),
    Total_Bill=('Bill_Amount', 'sum')
)
print(result)