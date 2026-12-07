using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.InputSystem;
using TMPro;

public class TitleCard : MonoBehaviour
{
    [Serializable]
    public class Entry
    {
        public Destination destination;     // the body this card belongs to
        public string title;
        [TextArea(2, 5)] public string body;
    }

    public ShipTravel travel;               // the ShipTravel on SpaceShip
    public Camera cam;                      // Main Camera
    public GameObject cardRoot;             // CardRoot, holding the background and both texts
    public TMP_Text titleText;
    public TMP_Text bodyText;
    public List<Entry> entries = new List<Entry>();

    [Header("Testing key")]
    public Key toggleKey = Key.C;           // press C in the Game view to show or hide

    public bool IsShowing { get; private set; }

    ShipTravel.State lastState;

    void Start()
    {
        lastState = travel.state;
        Hide();
    }

    void Update()
    {
        ShipTravel.State now = travel.state;
        if (now != lastState)
        {
            // Hide when a new warp starts, and show the card when the ship arrives
            if (now == ShipTravel.State.Warping) Hide();
            else if (lastState == ShipTravel.State.Warping && now == ShipTravel.State.Free) ShowFor(travel.destination);
            lastState = now;
        }

        // Keyboard test for the toggle
        Keyboard kb = Keyboard.current;
        if (kb != null && kb[toggleKey].wasPressedThisFrame) Toggle();

        // Keep the text facing the player
        if (IsShowing && cam != null)
            transform.rotation = Quaternion.LookRotation(transform.position - cam.transform.position);
    }

    // Called by a button's On Click in the headset, and by the keyboard key
    public void Toggle()
    {
        if (IsShowing) Hide();
        else ShowFor(travel.destination);
    }

    public void Hide()
    {
        IsShowing = false;
        cardRoot.SetActive(false);
    }

    void ShowFor(Destination d)
    {
        if (d == null) return;   // nothing to show yet, e.g. before the first arrival

        foreach (var e in entries)
        {
            if (e.destination != d) continue;

            titleText.text = e.title;
            bodyText.text = e.body;
            cardRoot.SetActive(true);
            IsShowing = true;
            return;
        }
        // No entry for this body, so nothing appears
    }
}