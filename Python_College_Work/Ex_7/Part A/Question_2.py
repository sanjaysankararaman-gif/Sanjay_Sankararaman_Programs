def assignment_analyser(file_name):
    f = open(file_name, 'r')
    a = f.readlines()
    l = len(a)
    words, char = 0, 0
    for i in a:
            for j in i:
                if j != '\n':
                    char +=1
            words+= len(i.rstrip('\n').split())

    f.close()
    return char, words, l


                
