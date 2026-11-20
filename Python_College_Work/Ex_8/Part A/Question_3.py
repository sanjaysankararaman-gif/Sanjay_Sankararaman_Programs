import numpy as np

aqi = np.array([ 
    [85, 92, 110, 95, 105], 
    [120, 135, 128, 140, 132], 
    [65, 70, 75, 68, 72], 
    [155, 160, 148, 170, 165] 
])

#(a)
print("(a)")
print("Dimensions: ",aqi.ndim)
print("Shape: ",aqi.shape)
print("Size: ", aqi.size)

print()

#(b)
print("(b)")
print("AQI readings of second station: ", aqi[1,::])
print("Readings recorded on the 4th day: ", aqi[::,3])

print()

#(c)
print("(c)")
print("AQI readings greater than 150", aqi[aqi > 150])

print()

#(d)
print("(d)")
print(np.where(aqi > 150))

print()

#(e)
print("(e)")
print("Stations which recorded atleast one AQI value greater than 150")
k = 1
for i in aqi:
    a = i[i > 150]
    if a.size >= 1:
        print("Station:",k)
        print(i)
    k += 1

print()

#(f)
print("(f)")
flat_ind = np.argmax(aqi)
row , col = np.unravel_index(flat_ind, aqi.shape)
print("Highest recorded AQI")
print("Station:", row + 1)
print(aqi[row, ::])

print()

#(g)
print("(g)")
k = 1
print("Number of days when each station recorded AQI greater than 100")
for i in aqi:
    print("Station: ", k)
    a = i[i > 100]
    print("Number of days: ",a.size)
    k += 1



