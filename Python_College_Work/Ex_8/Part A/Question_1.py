import numpy as np

sales = np.array([120,85,150,60,120,200])

#(a)
print("(a)")
print("Sales Data: ", sales)
print("Dimension: ", sales.ndim)
print("Shape: ", sales.shape)
print("Size: ", sales.size)

print()

#(b)
print("(b)")
print("Quantity of first three: ", sales[0:3])
print("Quantity of last three: ", sales[-1:-4:-1])

print()

#(c)
print("(c)")
print("Total quantity of products sold: ", np.sum(sales))
print("Difference between highest and lowest quantity: ", np.max(sales)-np.min(sales))

print()
#(d)
print("(d)")
asc = np.sort(sales)
print("Ascending order: ", asc)
desc = asc[::-1]
print("Descending order: ", desc)



print()

#(e)
print("(e)")
arr = np.unique(sales)
print("Unique sales values: ", arr)
print("Indices of arranged values: ", np.argsort(sales))

print()

#(f)
print("(f)")
print("Sales quanitity of products sold more than 100: ", sales[sales>100])

print()

#(g)
print("(g)")
print("Products with sales less than 100 units: ", np.where(sales < 100))
print("Highest Sales: ", np.argmax(sales))
print("Lowest Sales: ", np.argmin(sales))

