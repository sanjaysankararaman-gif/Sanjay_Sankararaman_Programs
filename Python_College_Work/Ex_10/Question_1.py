import sys

print(sys.argv)
args = sys.argv[1:]
marks = args[1:]

for i in range(len(args)):
    if i == 0:
        print("Student Name: ")
        print(args[i])
    elif i >=1:
        print("Marks in Subject",i)
        print(args[i])

def tot_marks():
    sum = 0
    for i in args[1:]:
        sum += float(i)
    avg = sum/len(args[1:])
    return sum, avg


def pass_fail():
    for i in marks:
        if float(i) >= 40:
            continue
        else:
            return "Fail"
    return "Pass"

def grade(avg):
    if avg >=90:
        return "Grade: A"
    elif avg >= 75 and avg < 90:
        return "Grade: B"
    elif avg >= 60 and avg < 75:
        return "Grade: C"
    elif avg >= 40 and avg < 60:
        return "Grade: D"
    else:
        return "Grade: F"

sum, avg = tot_marks()

print("Total: ", sum)
print("Average: ", avg)

print(grade(avg))


            





