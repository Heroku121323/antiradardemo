import SwiftUI
import MapKit

struct ContentView: View {
    @StateObject private var locationViewModel = LocationViewModel()
    
    var body: some View {
        ZStack(alignment: .top) {
            Map(
                coordinateRegion: $locationViewModel.region,
                showsUserLocation: true,
                annotationItems: locationViewModel.cameras
            ) { camera in
                MapAnnotation(coordinate: camera.coordinate) {
                    VStack(spacing: 2) {
                        Image(systemName: "camera.aperture")
                            .foregroundColor(.red)
                            .font(.title2)
                        if let speed = camera.speedLimit {
                            Text("\(speed) км/ч")
                                .font(.caption2)
                                .padding(2)
                                .background(Color.black.opacity(0.7))
                                .foregroundColor(.white)
                                .cornerRadius(4)
                        }
                    }
                }
            }
            .ignoresSafeArea()
            
            VStack(alignment: .leading, spacing: 8) {
                Text("Speed Camera Alert (iOS)")
                    .font(.headline)
                    .padding(8)
                    .background(.ultraThinMaterial)
                    .cornerRadius(8)
                
                HStack(spacing: 12) {
                    Text("Скорость: \(Int(locationViewModel.currentSpeedKmh)) км/ч")
                    Text("Ограничение: \(locationViewModel.currentSpeedLimitText)")
                }
                .font(.subheadline)
                .padding(8)
                .background(.ultraThinMaterial)
                .cornerRadius(8)
            }
            .padding(.top, 16)
            .padding(.horizontal, 16)
        }
        .onAppear {
            locationViewModel.requestLocation()
            locationViewModel.loadMockCameras()
        }
    }
}

struct ContentView_Previews: PreviewProvider {
    static var previews: some View {
        ContentView()
    }
}


