using UnityEngine;

public class LeverAnimator : MonoBehaviour
{
    public enum Mode { FollowVerticalInput, ShowWarpSequence }

    public Mode mode;
    public SpacecraftMove move;            // used by FollowVerticalInput
    public WarpVideoEffect warpVideo;      // used by ShowWarpSequence
    public float angle = 40f;
    public Vector3 axis = Vector3.right;
    public float smooth = 6f;

    Quaternion rest;

    void Start() { rest = transform.localRotation; }

    void Update()
    {
        float amount = 0f;
        if (mode == Mode.FollowVerticalInput && move != null) amount = move.VerticalInput;
        if (mode == Mode.ShowWarpSequence && warpVideo != null) amount = warpVideo.WarpSequenceActive ? 1f : 0f;

        Quaternion goal = rest * Quaternion.AngleAxis(amount * angle, axis);
        transform.localRotation = Quaternion.Slerp(transform.localRotation, goal, smooth * Time.deltaTime);
    }
}