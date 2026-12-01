members = [
    (101, "Arun", 12),
    (102, "Priya", 8),
    (103, "Karthik", 15),
    (104, "Meena", 5),
    (105, "Rahul", 10)
]

def membership_fee(games):
    return games * 100


print("All Member Records:")
for member in members:
    print(member)

member_dict = {}
for member_id, name, games in members:
    member_dict[member_id] = (name, games)


print("Member Fees:")
for member_id in member_dict:
    name, games = member_dict[member_id]
    print("Name: ", name, " Games: ", games, " Fee: ", membership_fee(games))


max_id = max(member_dict, key=lambda m: member_dict[m][1])
max_name, max_games = member_dict[max_id]
print("Maximum games played:")
print("ID: ", max_id, " Name: ", max_name, " Games: ", max_games)


search_id = int(input("\nEnter Member ID: "))
if search_id in member_dict:
    name, games = member_dict[search_id]
    print("Name: ", name)
    print("Games Played: ", games)
    print("Membership Fee: ", membership_fee(games))
else:
    print("Member not found.")


with open("members.txt", "w") as file:
    for member_id in member_dict:
        name, games = member_dict[member_id]
        file.write(f"{member_id}, {name}, {games}, {membership_fee(games)}\n")


print("Contents of members.txt:")
with open("members.txt", "r") as file:
    print(file.read())