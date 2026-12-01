import sys

def get_discount_rate(amount):
    if amount >= 10000:
        return 15
    elif amount >= 5000:
        return 10
    elif amount >= 2000:
        return 5
    else:
        return 0

customer_name = sys.argv[1]
product_name = sys.argv[2]
unit_price = float(sys.argv[3])
quantity = int(sys.argv[4])

print("Customer Name: ", customer_name)
print("Product Name: ", product_name)
print("Unit Price: ", unit_price)
print("Quantity: ", quantity)

purchase_amount = unit_price * quantity
discount_rate = get_discount_rate(purchase_amount)
discount_amount = purchase_amount * discount_rate / 100
final_bill = purchase_amount - discount_amount

print("Purchase Amount: ", purchase_amount)
print("Discount Rate: ", discount_rate, "%")
print("Discount Amount: ", discount_amount)
print("Final Bill Amount: ", final_bill)