patients = {
    1001: ("Arun Kumar", 35, "Cardiology", 500),
    1002: ("Priya Sharma", 28, "Neurology", 600),
    1003: ("Karthik Raj", 45, "Orthopaedics", 400),
    1004: ("Meena Devi", 32, "Cardiology", 500),
    1005: ("Rahul Kumar", 50, "Neurology", 600)
}


print("All Patient Records:")
for patient_id in patients:
    name, age, dept, fee = patients[patient_id]
    print(patient_id, name, age, dept, fee)


dept_name = input("\nEnter a department: ")
print("Patients in", dept_name, ":")
for patient_id in patients:
    name, age, dept, fee = patients[patient_id]
    if dept.lower() == dept_name.lower():
        print(name)


total_fees = sum(p[3] for p in patients.values())
highest_fee = max(p[3] for p in patients.values())
print("Total Consultation Fees: ", total_fees)
print("Highest Consultation Fee: ", highest_fee)
print("Patient(s) paying the highest fee:")
for patient_id in patients:
    name, age, dept, fee = patients[patient_id]
    if fee == highest_fee:
        print(patient_id, name)


search_id = int(input("\nEnter Patient ID: "))
if search_id in patients:
    name, age, dept, fee = patients[search_id]
    print("Name: ", name)
    print("Age: ", age)
    print("Department: ", dept)
    print("Fee: ", fee)
else:
    print("Patient not found.")


new_id = int(input("\nEnter new Patient ID: "))
new_name = input("Enter name: ")
new_age = int(input("Enter age: "))
new_dept = input("Enter department: ")
new_fee = int(input("Enter consultation fee: "))
patients[new_id] = (new_name, new_age, new_dept, new_fee)
print("Patient added.")


with open("patient_records.txt", "w") as file:
    for patient_id in patients:
        name, age, dept, fee = patients[patient_id]
        file.write(f"{patient_id}, {name}, {age}, {dept}, {fee}\n")


print("Contents of patient_records.txt:")
with open("patient_records.txt", "r") as file:
    print(file.read())


report_dept = input("\nEnter a department for the report: ")
with open("department_report.txt", "w") as file:
    file.write(f"Patients in {report_dept}\n")
    for patient_id in patients:
        name, age, dept, fee = patients[patient_id]
        if dept.lower() == report_dept.lower():
            file.write(f"{patient_id}, {name}, {age}, {fee}\n")
print("department_report.txt has been created.")