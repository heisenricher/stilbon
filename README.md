# Stilbon

Stilbon is an offline Android utility for processing PDF files. It does not use internet connections, external servers, or cloud-based tools. All tasks run locally on your device. This guarantees your documents remain private.

The application is built using Jetpack Compose, Kotlin, Hilt, and WorkManager. PDF manipulation is handled by the PDFBox Android port and native Android rendering APIs.

## Features

1. PDF Compression. Supports quality-based slider settings and target file size limits. It extracts images, compresses them, and replaces them inside the document structure. It handles duplicate images and composites transparent elements on white.
2. Image to PDF. Converts multiple image formats (JPG, PNG, WEBP, BMP, HEIC, GIF first frame) into a single PDF. It preserves the original image dimensions and allows manual reordering in the list.
3. PDF to Image. Renders PDF pages into PNG, JPEG, or WEBP images using the native Android PdfRenderer.
4. Merge PDF. Merges multiple documents preserving layout structure, fonts, and vector elements.
5. Split PDF. Extracts specific page groups based on custom user inputs (such as 1-5,7,10-20) and outputs separate files.

## Technical Structure

The code is organized using clean architecture principles. It separates the data layer from the domain and UI logic. WorkManager executes all operations in background tasks to prevent crashes and UI freezing. The app requests no network permissions in its manifest, keeping data storage strictly local.

Files are automatically saved to the system Downloads directory under a Stilbon subfolder. This avoids permission requests on modern Android versions.

## Download

Get the latest build of the application:
* [download here](https://github.com/heisenricher/stilbon/releases/latest)
* [see all versions](https://github.com/heisenricher/stilbon/releases)

## Build Requirements

To build the project yourself, you need:
* Android Studio (Koala or newer recommended)
* JDK 17 or 21
* Android SDK 33 or higher
