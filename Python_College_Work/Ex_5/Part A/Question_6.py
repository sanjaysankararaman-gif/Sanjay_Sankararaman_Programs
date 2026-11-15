mat1, mat2 = [],[]
def enter_ele_mat(mat):
    for i in range(int(input("Enter number of rows"))):
        l=[]
        a=int(input("Enter element 1 in row",i,"="))
        b=int(input("Enter element 2 in row",i,"="))
        l.append([a,b])
        mat.append(l)

def mat_check(mat1, mat2):
    if len(mat1) == len(mat2):
        if len(mat1[0]) == len(mat2[0]):
            return True
        else:
            return False
    else:
        return False


def mat_addition(mat1, mat2):
    add = []
    if mat_check(mat1, mat2):
        for i in range(len(mat1)):
            l = []
            for j in range(len(mat1[0])):
                l.append(mat1[i][j] + mat2[i][j])
            add.append(l)
    return add

def mat_multi(mat1, mat2):
    multi = []
    if len(mat1[0]) == len(mat2):
        for i in range(len(mat1)):
            l = []
            for j in range(len(mat2[0])):
                a = 0
                for k in range(len(mat2)):
                    a += mat1[i][k] * mat2[k][j]
                    l.append(a)
            multi.append(l)
        return multi
    else:
        return "Invalid matrices"
        