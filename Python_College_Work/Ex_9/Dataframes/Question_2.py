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
df.loc[df["Consumer_ID"] == 103, 'Units_Consumed'] = 200
print(df[['Consumer_ID','Units_Consumed']])

print()

#(b)
print("(b)")
df['Revised_Bill'] = df['Bill_Amount'] + df['Bill_Amount'] * 0.05

print(df)

print()

#(c)
print("(c)")
df[len(df)] = [108, "Lakshmi", 'Velachery', 300, 1500, 'February']
print(df)

print()

#(d)
print("(d)")
df.loc[df['Consumer_ID'] == 104, 'Billing_Month'] = 'February'
print(df)

print()

#(e)
print("(e)")
df.drop(columns=['Consumer_ID'])
print(df)
