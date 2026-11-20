import numpy as np

consumption = np.array([ 
    [12, 15, 14, 18], 
    [20, 22, 19, 25], 
    [8, 10, 9, 11], 
    [25, 28, 30, 27], 
    [15, 17, 16, 19] 
])

#(a)
print("(a)")
print("Dimensions: ", consumption.ndim)
print("Shape: ", consumption.shape)
print("Size: ", consumption.size)

print()

#(b)
print("(b)")
print("Consumption records of the fourth household: ", consumption[3, ::])
print("Readings recorded on first two days of all households: ", consumption[::, 0:2])

print()

#(d)
print("(d)")
new_col = np.array([[16], [24], [12], [32], [20]])
consumption = np.append(consumption, new_col, axis=1)
print(consumption)

print()

#(c)
print("(c)")
new_rol = np.array([18, 20, 22, 24])
consumption = np.append(consumption, new_rol, axis=0)

print()

#(e)
print("(e)")
new = np.delete(consumption, 2, axis=0)
print(new)

print()

#(f)
print("(f)")
print("Households whose consumption on a day was greater than 25")
k = 1
for i in consumption:
    a = i[i > 25]
    if a.size >=1:
        print("Household: ", k)
    k += 1

print()

#(g)
print("(g)")
print("household indices that have at least one consumption reading matching any of the values [10, 20, 30]")
print(np.asin(consumption, [10,20,30])
    
