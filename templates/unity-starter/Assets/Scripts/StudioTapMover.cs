using UnityEngine;

/// <summary>Optional 3D tap-to-move example for a scene in your own game.</summary>
public class StudioTapMover : MonoBehaviour
{
    [SerializeField] private float speed = 4f;
    private Vector3 target;
    private StudioModMenu settings;
    private readonly Plane movementPlane = new Plane(Vector3.up, Vector3.zero);

    private void Start()
    {
        target = transform.position;
        settings = FindObjectOfType<StudioModMenu>();
    }

    private void Update()
    {
        if (Input.touchCount > 0 && Input.GetTouch(0).phase == TouchPhase.Began)
            SetTarget(Input.GetTouch(0).position);
        else if (Input.GetMouseButtonDown(0))
            SetTarget(Input.mousePosition);
        target.y = transform.position.y;
        float effectiveSpeed = speed * (settings != null ? settings.Sensitivity : 1f);
        transform.position = Vector3.MoveTowards(transform.position, target, effectiveSpeed * Time.deltaTime);
    }

    private void SetTarget(Vector2 screenPoint)
    {
        if (Camera.main == null) return;
        Ray ray = Camera.main.ScreenPointToRay(screenPoint);
        if (movementPlane.Raycast(ray, out float distance))
            target = ray.GetPoint(distance);
    }
}
