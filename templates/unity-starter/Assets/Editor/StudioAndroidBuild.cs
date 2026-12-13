#if UNITY_EDITOR
using System.IO;
using System.Linq;
using UnityEditor;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.SceneManagement;

namespace AIModStudio.Editor
{
    /// <summary>Creates a tiny demo scene only when the project contains no scenes, then builds Android APK.</summary>
    public static class StudioAndroidBuild
    {
        public static void PerformBuild()
        {
            var scenePaths = AssetDatabase.FindAssets("t:Scene", new[] { "Assets" })
                .Select(AssetDatabase.GUIDToAssetPath)
                .Where(path => path.EndsWith(".unity"))
                .OrderBy(path => path)
                .ToArray();

            if (scenePaths.Length == 0)
                scenePaths = new[] { CreateDemoScene() };

            EditorBuildSettings.scenes = scenePaths
                .Select(path => new EditorBuildSettingsScene(path, true))
                .ToArray();

            Directory.CreateDirectory("build/Android");
            PlayerSettings.companyName = "AI MOD STUDIO User Project";
            if (string.IsNullOrWhiteSpace(PlayerSettings.GetApplicationIdentifier(BuildTargetGroup.Android)))
                PlayerSettings.SetApplicationIdentifier(BuildTargetGroup.Android, "com.aimodstudio.usergame");

            var options = new BuildPlayerOptions
            {
                scenes = scenePaths,
                locationPathName = "build/Android/AI-MOD-STUDIO.apk",
                target = BuildTarget.Android,
                options = BuildOptions.None
            };
            BuildReport report = BuildPipeline.BuildPlayer(options);
            if (report.summary.result != BuildResult.Succeeded)
                throw new BuildFailedException("Android build failed: " + report.summary.result + " / " + report.summary.totalErrors + " errors.");
            Debug.Log("AI MOD STUDIO Android APK: " + options.locationPathName);
        }

        private static string CreateDemoScene()
        {
            var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
            var cameraObject = new GameObject("Main Camera");
            var camera = cameraObject.AddComponent<Camera>();
            camera.tag = "MainCamera";
            camera.orthographic = true;
            camera.orthographicSize = 7.5f;
            camera.backgroundColor = new Color(0.055f, 0.04f, 0.10f);
            cameraObject.transform.position = new Vector3(0f, 9f, -8f);
            cameraObject.transform.rotation = Quaternion.Euler(48f, 0f, 0f);

            var lightObject = new GameObject("Directional Light");
            var light = lightObject.AddComponent<Light>();
            light.type = LightType.Directional;
            light.intensity = 1.15f;
            lightObject.transform.rotation = Quaternion.Euler(50f, -30f, 0f);

            var floor = GameObject.CreatePrimitive(PrimitiveType.Plane);
            floor.name = "Neon Arena";
            floor.transform.localScale = new Vector3(1.5f, 1f, 1.5f);
            var player = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            player.name = "Tap To Move Player";
            player.transform.position = new Vector3(0f, 0.55f, 0f);
            player.AddComponent<StudioTapMover>();

            var menu = new GameObject("Studio Settings Menu");
            menu.AddComponent<StudioBootstrap>();

            const string folder = "Assets/Scenes";
            Directory.CreateDirectory(folder);
            AssetDatabase.Refresh();
            const string path = folder + "/StudioDemo.unity";
            EditorSceneManager.SaveScene(scene, path);
            return path;
        }
    }
}
#endif
