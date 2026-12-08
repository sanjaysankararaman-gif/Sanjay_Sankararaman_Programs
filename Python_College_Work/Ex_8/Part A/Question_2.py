import numpy as np

calories = np.array([ 
    [250, 300, 280, 350], 
    [180, 220, 200, 240], 
    [400, 380, 420, 450], 
    [150, 170, 160, 190], 
    [320, 340, 310, 360] 
])

#(a)
print("(a)")
print("Dimension: ", calories.ndim)
print("Size: ", calories.size)
print("Shape: ", calories.shape)
print("Data Type: ", calories.dtype)

print()

#(b)
print("(b)")
print("Calorie values of 3rd member across all sessions: ", calories[2,::])
print("Calories values of first 2 sessions of all members: ", calories[::,0:2])

print()

#(c)
print("(c)")
print("Total calories burned by each member: ", np.sum(calories, axis=1))

print()

#(d)
print("(d)")
arr = np.sum(calories, axis=1)
print("Maximum total calories: ", np.argmax(arr))
print("Minimum total calories: ", np.argmin(arr))

print()

#(e)
print("(e)")
arr1 = np.sum(calories, axis=0)
print("Total calories burned in each session: ", arr1)
print("Session with maximum calories burnt: ", np.argmax(arr1))

print()

#(f)
print("(f)")
print("Workout records of members with more than 1200 calories burnt:")
for i in np.where(arr > 1200):
    print("Member", i+1)
    print(calories[i, ::])

print()

#(g)
print("(g)")
print("Highest individual calorie burnt: ", np.max(calories))
row, col = np.unravel_index(np.argmax(calories), calories.shape)
print("Member: ", row + 1)


    
