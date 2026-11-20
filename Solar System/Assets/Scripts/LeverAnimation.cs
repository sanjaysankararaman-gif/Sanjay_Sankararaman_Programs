using UnityEngine;

public class LeverAnimator : MonoBehaviour
{
    public enum Mode { FollowVerticalInput, ShowWarpEngaged }

    public Mode mode;
    public SpacecraftMove move;     // used by FollowVerticalInput
    public ShipTravel travel;       // used by ShowWarpEngaged
    public float angle = 25f;       // how far the lever swings
    public Vector3 axis = Vector3.right;
    public float smooth = 6f;

    Quaternion rest;

    void Start() { rest = transform.localRotation; }

    void Update()
    {
        float amount = 0f;
        if (mode == Mode.FollowVerticalInput && move != null) amount = move.VerticalInput;
        if (mode == Mode.ShowWarpEngaged && travel != null) amount = travel.state != ShipTravel.State.Free ? 1f : 0f;

        Quaternion goal = rest * Quaternion.AngleAxis(amount * angle, axis);
        transform.localRotation = Quaternion.Slerp(transform.localRotation, goal, smooth * Time.deltaTime);
    }
}