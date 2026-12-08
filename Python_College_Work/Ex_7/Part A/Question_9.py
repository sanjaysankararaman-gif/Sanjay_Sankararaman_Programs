f = open('secret.txt', 'r')
f1 = open('decoded.txt', 'w+')

a = f.readlines()
l = []
for i in range(len(a)):
    l.append(a[i].rstrip('\n'))
for i in l[::-1]:
    f1.write(i[::-1] + '\n')

f1.seek(0)
b = f1.readline()
while b:
    print(b)
    b = f1.readline()

f.close()
f1.close()


        
