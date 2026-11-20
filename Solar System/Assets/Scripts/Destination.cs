using UnityEngine;
using UnityEngine.XR.Interaction.Toolkit.Interactables;   // XRI 3.x. If this line errors, use: using UnityEngine.XR.Interaction.Toolkit;

[RequireComponent(typeof(XRSimpleInteractable))]
public class Destination : MonoBehaviour
{
    public string displayName = "Earth";
    public float stopDistance = 1.2f;   // how far from the body's center the ship stops

    void Start()
    {
        ShipTravel ship = FindAnyObjectByType<ShipTravel>();
        GetComponent<XRSimpleInteractable>().selectEntered.AddListener(_ => ship.SetDestination(this));
    }
}