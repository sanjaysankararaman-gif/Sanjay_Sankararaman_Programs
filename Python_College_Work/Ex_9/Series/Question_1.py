import pandas as pd

rainfall = pd.Series([12, 0, 25, 8, 45, 0, 18], index=['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'])

#(b)
print("(b)")
print(rainfall)

print()

#(c)
print("(c)")
print(rainfall['Wednesday'])

print()

#(d)
print("(d)")
print(rainfall[1:5])

print()

#(e)
print("(e)")
print(rainfall > 15)

print()

#(f)
print("(f)")
print(rainfall.sum())

print()

#(g)
print("(g)")
print("Average: ", rainfall.mean())
print("Maximum: ", rainfall.max())
print("Minimum: ", rainfall.min())

print()

#(h)
print("(h)")
rainfall = rainfall + 5
print(rainfall)

print()

#(i)
print("(i)")
print(rainfall[rainfall == 0])

print()


#(j)
print("(j)")
rainfall['Monday (Next Week)'] = 30

print(rainfall)

print()

#(k)
print("(k)")
rainfall.drop("Sunday")
print(rainfall)

print()

#(l)
print("(l)")
print("Descending order: ")
print(rainfall.sort_values(ascending=False))


print()

#(m)
print("(m)")
print("Ascending order of days label alphabetical: ")
print(rainfall.sort_index(level=1))

